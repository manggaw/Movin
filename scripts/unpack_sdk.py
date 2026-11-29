import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, ".sdk-cache")


def unpack(zip_name, out_subdir):
    zpath = os.path.join(CACHE, zip_name)
    dest = os.path.join(CACHE, out_subdir)
    os.makedirs(dest, exist_ok=True)
    with zipfile.ZipFile(zpath, "r") as zf:
        zf.extractall(dest)
    os.remove(zpath)
    print(f"Extracted and removed {zip_name} -> {dest}")


def find_file(base_dir, filename):
    for dirpath, _, filenames in os.walk(base_dir):
        for fn in filenames:
            if fn.lower() == filename.lower():
                return os.path.join(dirpath, fn)
    return None


def main():
    unpack("build-tools.zip", "build-tools")
    unpack("platform.zip", "platform")

    required = {
        "aapt2.exe": find_file(os.path.join(CACHE, "build-tools"), "aapt2.exe"),
        "zipalign.exe": find_file(os.path.join(CACHE, "build-tools"), "zipalign.exe"),
        "d8.jar": find_file(os.path.join(CACHE, "build-tools"), "d8.jar"),
        "apksigner.jar": find_file(os.path.join(CACHE, "build-tools"), "apksigner.jar"),
        "android.jar": find_file(os.path.join(CACHE, "platform"), "android.jar"),
    }
    for name, path in required.items():
        if not path or not os.path.isfile(path):
            raise RuntimeError(f"Missing required SDK tool: {name}")
        print(f"OK {name}: {path}")


if __name__ == "__main__":
    main()
