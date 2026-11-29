import json
import os
import re
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
XML_PATH = os.path.join(ROOT, ".sdk-cache", "repository2-3.xml")
OUT_JSON = os.path.join(ROOT, ".sdk-cache", "urls.json")
BASE = "https://dl.google.com/android/repository/"


def strip_ns(tag):
    return tag.split("}", 1)[-1] if "}" in tag else tag


def find_child_text(elem, target):
    for ch in elem:
        if strip_ns(ch.tag) == target and ch.text:
            return ch.text.strip()
    return None


def find_children(elem, target):
    return [ch for ch in elem if strip_ns(ch.tag) == target]


def parse_ver(ver_str):
    parts = re.findall(r"\d+", ver_str)
    return tuple(int(x) for x in parts)


def main():
    tree = ET.parse(XML_PATH)
    root = tree.getroot()

    platform_candidates = []
    build_tool_candidates = []

    for pkg in root.iter():
        if strip_ns(pkg.tag) != "remotePackage":
            continue
        path = pkg.attrib.get("path", "")
        if "rc" in path.lower() or "alpha" in path.lower() or "beta" in path.lower():
            continue

        # Check channel (channel-0 is stable)
        chan_elems = find_children(pkg, "channelRef")
        if chan_elems and chan_elems[0].attrib.get("ref", "channel-0") != "channel-0":
            continue

        archives_elems = find_children(pkg, "archives")
        if not archives_elems:
            continue

        for arch in find_children(archives_elems[0], "archive"):
            host_os = find_child_text(arch, "host-os")
            host_arch = find_child_text(arch, "host-arch")
            comp = find_children(arch, "complete")
            if not comp:
                continue
            url = find_child_text(comp[0], "url")
            if not url:
                continue

            if path in ("platforms;android-34", "platforms;android-35"):
                if host_os in (None, "", "windows"):
                    prio = 2 if path == "platforms;android-34" else 1
                    platform_candidates.append((prio, path, BASE + url))

            elif path.startswith("build-tools;"):
                ver = path.split(";", 1)[1]
                vtuple = parse_ver(ver)
                if not vtuple or vtuple[0] not in (34, 35):
                    continue
                if host_os == "windows" and host_arch in (None, "", "x64", "x86_64", "x86"):
                    # Prefer x64 over x86, and 34/35 stable
                    arch_prio = 2 if host_arch in ("x64", "x86_64", None, "") else 1
                    build_tool_candidates.append((vtuple, arch_prio, path, BASE + url))

    if not platform_candidates:
        raise RuntimeError("No platform-34/35 archive found in repository2-3.xml")
    if not build_tool_candidates:
        raise RuntimeError("No Windows build-tools 34/35 archive found in repository2-3.xml")

    platform_candidates.sort(reverse=True)
    build_tool_candidates.sort(reverse=True)

    plat_url = platform_candidates[0][2]
    bt_url = build_tool_candidates[0][3]

    data = {
        "platform_path": platform_candidates[0][1],
        "platform_url": plat_url,
        "build_tools_path": build_tool_candidates[0][2],
        "build_tools_url": bt_url,
    }
    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    print(json.dumps(data, indent=2))


if __name__ == "__main__":
    main()
