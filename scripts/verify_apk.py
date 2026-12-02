import os
import shutil
import subprocess
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, ".sdk-cache")
BUILD = os.path.join(ROOT, "build")
APK_PATH = os.path.join(ROOT, "Movin.apk")


def find_file(base_dir, filename):
    for dirpath, _, filenames in os.walk(base_dir):
        for fn in filenames:
            if fn.lower() == filename.lower():
                return os.path.join(dirpath, fn)
    raise FileNotFoundError(f"Missing {filename}")


def run(cmd, desc):
    res = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True)
    if res.returncode != 0:
        print(res.stdout)
        print(res.stderr)
        raise RuntimeError(f"Verification failed ({desc})")
    return res.stdout + "\n" + res.stderr


def main():
    aapt2 = find_file(os.path.join(CACHE, "build-tools"), "aapt2.exe")
    zipalign = find_file(os.path.join(CACHE, "build-tools"), "zipalign.exe")
    apksigner_jar = find_file(os.path.join(CACHE, "build-tools"), "apksigner.jar")

    # 1. Run pure JVM unit tests against compiled app classes
    classes_dir = os.path.join(BUILD, "classes")
    test_out = os.path.join(BUILD, "test-classes")
    os.makedirs(test_out, exist_ok=True)
    run([
        "javac", "-source", "8", "-target", "8", "-Xlint:-options", "-encoding", "UTF-8",
        "-cp", classes_dir,
        "-d", test_out,
        os.path.join(ROOT, "scripts", "TestSuite.java"),
    ], "compile TestSuite.java")
    sep = ";" if os.name == "nt" else ":"
    unit_out = run(["java", "-cp", f"{classes_dir}{sep}{test_out}", "TestSuite"], "run TestSuite")
    assert "JAVA_UNIT_TESTS_PASSED" in unit_out
    print("OK 1/6: JVM unit tests passed")

    # 2. Check APK existence & size
    assert os.path.isfile(APK_PATH), "Movin.apk missing"
    size_bytes = os.path.getsize(APK_PATH)
    assert size_bytes > 30_000, f"APK unexpectedly small: {size_bytes}"
    print(f"OK 2/6: Movin.apk exists ({size_bytes / 1024:.1f} KB)")

    # 3. Verify 4-byte zipalign
    run([zipalign, "-c", "4", APK_PATH], "zipalign check")
    print("OK 3/6: zipalign 4-byte alignment verified")

    # 4. Verify cryptographic APK signatures (v1 + v2 + v3)
    sig_out = run([
        "java",
        "-Dfile.encoding=UTF-8",
        "--add-exports=jdk.crypto.cryptoki/sun.security.pkcs11=ALL-UNNAMED",
        "--enable-native-access=ALL-UNNAMED",
        "-jar", apksigner_jar,
        "verify", "--verbose", "--print-certs", APK_PATH,
    ], "apksigner verify")
    assert "Verifies" in sig_out, sig_out
    assert "Verified using v2 scheme (APK Signature Scheme v2): true" in sig_out, sig_out
    assert "Verified using v3 scheme (APK Signature Scheme v3): true" in sig_out, sig_out
    print("OK 4/6: APK v2 + v3 cryptographic signatures verified")

    # 5. Verify manifest badging & zero permissions
    badging = run([aapt2, "dump", "badging", APK_PATH], "aapt2 dump badging")
    assert "package: name='id.movin.app'" in badging, badging
    assert "versionCode='2'" in badging and "versionName='1.1'" in badging, badging
    assert "minSdkVersion:'26'" in badging, badging
    assert "targetSdkVersion:'34'" in badging, badging
    assert "launchable-activity: name='id.movin.app.MainActivity'" in badging, badging
    assert "application-label:" in badging and "Movin'" in badging, badging
    assert "uses-permission:" not in badging, f"Unexpected permission in APK:\n{badging}"
    print("OK 5/6: Manifest badging (id.movin.app / Movin') & zero permissions verified")

    # 6. Inspect APK zip internals, bundled fonts, SFX, & ensure zero HTML/CSS/JS anywhere
    expected_fonts = (
        "res/font/barlow_condensed_bold.ttf",
        "res/font/barlow_condensed_extrabold.ttf",
        "res/font/barlow_condensed_extrabold_italic.ttf",
        "res/font/plus_jakarta_sans_medium.ttf",
        "res/font/plus_jakarta_sans_semibold.ttf",
        "res/font/plus_jakarta_sans_bold.ttf",
    )
    with zipfile.ZipFile(APK_PATH, "r") as zf:
        names = zf.namelist()
        assert "classes.dex" in names, "classes.dex missing"
        assert "resources.arsc" in names, "resources.arsc missing"
        arsc_info = zf.getinfo("resources.arsc")
        assert arsc_info.compress_type == zipfile.ZIP_STORED, "resources.arsc must be uncompressed!"
        for wav_entry in ("res/raw/sfx_fire.wav", "res/raw/sfx_cat_roar.wav", "res/raw/sfx_bell_ting.wav"):
            assert wav_entry in names, f"{wav_entry} missing from APK"
            assert zf.getinfo(wav_entry).compress_type == zipfile.ZIP_STORED, f"{wav_entry} must be uncompressed!"
        for font_entry in expected_fonts:
            assert font_entry in names, f"{font_entry} missing from APK"
        dex_bytes = zf.read("classes.dex")
        assert dex_bytes.startswith(b"dex\n"), "Invalid DEX header"
        for n in names:
            assert not n.lower().endswith((".html", ".htm", ".css", ".js")), f"Web file inside APK: {n}"

    for dp, dirnames, fns in os.walk(ROOT):
        dirnames[:] = [d for d in dirnames if d not in (".sdk-cache", "build")]
        for fn in fns:
            assert not fn.lower().endswith((".html", ".htm", ".css", ".js", ".webmanifest")), f"Web file in repo: {fn}"

    # Clean intermediate build directory
    if os.path.exists(BUILD):
        shutil.rmtree(BUILD)

    print("OK 6/6: Uncompressed resources.arsc, bundled fonts, SFX, valid DEX, and zero Web files verified")
    print("ALL APK VERIFICATION CHECKS PASSED")


if __name__ == "__main__":
    main()
