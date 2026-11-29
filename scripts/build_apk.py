import os
import shutil
import subprocess
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, ".sdk-cache")
BUILD = os.path.join(ROOT, "build")
APK_OUT = os.path.join(ROOT, "Movin.apk")


def find_file(base_dir, filename):
    for dirpath, _, filenames in os.walk(base_dir):
        for fn in filenames:
            if fn.lower() == filename.lower():
                return os.path.join(dirpath, fn)
    raise FileNotFoundError(f"Could not find {filename} under {base_dir}")


def run(cmd, desc):
    print(f"==> {desc}")
    res = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True)
    if res.returncode != 0:
        print("STDOUT:\n", res.stdout)
        print("STDERR:\n", res.stderr)
        raise RuntimeError(f"Step failed ({desc}) with exit code {res.returncode}")
    if res.stdout.strip():
        print(res.stdout.strip())


def main():
    aapt2 = find_file(os.path.join(CACHE, "build-tools"), "aapt2.exe")
    zipalign = find_file(os.path.join(CACHE, "build-tools"), "zipalign.exe")
    d8_jar = find_file(os.path.join(CACHE, "build-tools"), "d8.jar")
    apksigner_jar = find_file(os.path.join(CACHE, "build-tools"), "apksigner.jar")
    lambda_stubs = find_file(os.path.join(CACHE, "build-tools"), "core-lambda-stubs.jar")
    android_jar = find_file(os.path.join(CACHE, "platform"), "android.jar")

    if os.path.exists(BUILD):
        shutil.rmtree(BUILD)
    os.makedirs(os.path.join(BUILD, "gen"), exist_ok=True)
    os.makedirs(os.path.join(BUILD, "classes"), exist_ok=True)
    os.makedirs(os.path.join(BUILD, "dex"), exist_ok=True)

    res_dir = os.path.join(ROOT, "app", "src", "main", "res")
    manifest = os.path.join(ROOT, "app", "src", "main", "AndroidManifest.xml")
    compiled_res = os.path.join(BUILD, "compiled_res.zip")
    unaligned_apk = os.path.join(BUILD, "unaligned.apk")
    unsigned_apk = os.path.join(BUILD, "unsigned.apk")
    aligned_apk = os.path.join(BUILD, "aligned.apk")
    classes_jar = os.path.join(BUILD, "classes.jar")
    keystore = os.path.join(CACHE, "movin-release-key.p12")

    # 1. Compile Android XML & PNG resources
    run([aapt2, "compile", "--dir", res_dir, "-o", compiled_res], "aapt2 compile resources")

    # 2. Link resources & generate R.java
    run([
        aapt2, "link",
        "-o", unaligned_apk,
        "-I", android_jar,
        "--manifest", manifest,
        "--java", os.path.join(BUILD, "gen"),
        "--auto-add-overlay",
        compiled_res,
    ], "aapt2 link manifest & resources")

    # 3. Compile Java sources (Java 11 bytecode against android.jar)
    java_files = []
    for src_root in (os.path.join(BUILD, "gen"), os.path.join(ROOT, "app", "src", "main", "java")):
        for dp, _, fns in os.walk(src_root):
            for fn in fns:
                if fn.endswith(".java"):
                    java_files.append(os.path.join(dp, fn))
    java_files.sort()

    sources_txt = os.path.join(BUILD, "sources.txt")
    with open(sources_txt, "w", encoding="utf-8") as f:
        for jf in java_files:
            f.write('"' + jf.replace("\\", "/") + '"\n')

    sep = ";" if os.name == "nt" else ":"
    run([
        "javac",
        "-source", "8",
        "-target", "8",
        "-bootclasspath", f"{android_jar}{sep}{lambda_stubs}",
        "-encoding", "UTF-8",
        "-Xlint:-options",
        "-d", os.path.join(BUILD, "classes"),
        "@" + sources_txt,
    ], f"javac compile ({len(java_files)} source files)")

    # 4. Pack all .class files (including inner/lambda $ classes) into classes.jar
    classes_dir = os.path.join(BUILD, "classes")
    class_count = 0
    with zipfile.ZipFile(classes_jar, "w", compression=zipfile.ZIP_STORED) as zf:
        for dp, _, fns in os.walk(classes_dir):
            for fn in fns:
                if fn.endswith(".class"):
                    full = os.path.join(dp, fn)
                    rel = os.path.relpath(full, classes_dir).replace("\\", "/")
                    zf.write(full, rel)
                    class_count += 1
    print(f"==> Packed {class_count} compiled .class files into classes.jar")

    # 5. DEX compilation via D8
    run([
        "java",
        "-cp", d8_jar,
        "com.android.tools.r8.D8",
        "--release",
        "--min-api", "26",
        "--lib", android_jar,
        "--output", os.path.join(BUILD, "dex"),
        classes_jar,
    ], "D8 DEX compilation")

    dex_file = os.path.join(BUILD, "dex", "classes.dex")
    if not os.path.isfile(dex_file):
        raise RuntimeError("D8 did not produce classes.dex")

    # 6. Append classes.dex to APK while preserving uncompressed resources.arsc
    shutil.copyfile(unaligned_apk, unsigned_apk)
    with zipfile.ZipFile(unsigned_apk, "a") as apk_zip:
        apk_zip.write(dex_file, "classes.dex", compress_type=zipfile.ZIP_DEFLATED)

    # 7. Align APK on 4-byte boundaries
    run([zipalign, "-f", "-p", "4", unsigned_apk, aligned_apk], "zipalign 4-byte alignment")

    # 8. Generate signing keystore if not cached yet
    if not os.path.isfile(keystore):
        run([
            "keytool", "-genkeypair",
            "-keystore", keystore,
            "-storetype", "PKCS12",
            "-storepass", "android123",
            "-keypass", "android123",
            "-alias", "movin",
            "-keyalg", "RSA",
            "-keysize", "2048",
            "-validity", "10000",
            "-dname", "CN=Movin, OU=Mobile, O=Movin, L=Jakarta, S=DKI, C=ID",
        ], "keytool generate PKCS12 keystore")

    # 9. Sign APK with v1 + v2 + v3 signature schemes
    run([
        "java",
        "-Dfile.encoding=UTF-8",
        "--add-exports=jdk.crypto.cryptoki/sun.security.pkcs11=ALL-UNNAMED",
        "--enable-native-access=ALL-UNNAMED",
        "-jar", apksigner_jar,
        "sign",
        "--ks", keystore,
        "--ks-pass", "pass:android123",
        "--key-pass", "pass:android123",
        "--v1-signing-enabled", "true",
        "--v2-signing-enabled", "true",
        "--v3-signing-enabled", "true",
        "--out", APK_OUT,
        aligned_apk,
    ], "apksigner v1+v2+v3 signing")

    size_kb = os.path.getsize(APK_OUT) / 1024.0
    print(f"SUCCESS: Built {APK_OUT} ({size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
