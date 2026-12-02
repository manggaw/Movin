import os
import re
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT_DIR = os.path.join(ROOT, "app", "src", "main", "res", "font")

# Android 2.2 / WebKit 533 User-Agent makes Google Fonts CSS2 serve static .ttf instances
UA_LIST = [
    "Mozilla/5.0 (Linux; U; Android 2.2; en-us; Nexus One Build/FRF91) AppleWebKit/533.1 (KHTML, like Gecko) Version/4.0 Mobile Safari/533.1",
    "Python-urllib/3.11",
]


def fetch_bytes(url, ua=UA_LIST[0]):
    req = urllib.request.Request(url, headers={"User-Agent": ua})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return resp.read()


def resolve_google_ttf(family_query, style, weight):
    last_css = ""
    for ua in UA_LIST:
        css_url = f"https://fonts.googleapis.com/css2?family={family_query}"
        css = fetch_bytes(css_url, ua).decode("utf-8", errors="replace")
        last_css = css
        blocks = re.findall(r"@font-face\s*\{([^}]+)\}", css)
        for b in blocks:
            st_m = re.search(r"font-style:\s*(\w+)", b)
            wt_m = re.search(r"font-weight:\s*(\d+)", b)
            url_m = re.search(r"url\((https://[^)]+\.ttf)\)", b)
            if st_m and wt_m and url_m:
                if st_m.group(1) == style and int(wt_m.group(1)) == weight:
                    return url_m.group(1)
    raise RuntimeError(f"Could not find static TTF for {family_query} ({style}, {weight}) in CSS:\n{last_css}")


def main():
    os.makedirs(FONT_DIR, exist_ok=True)
    specs = [
        ("barlow_condensed_bold.ttf", "Barlow+Condensed:ital,wght@0,700;0,800;1,800", "normal", 700),
        ("barlow_condensed_extrabold.ttf", "Barlow+Condensed:ital,wght@0,700;0,800;1,800", "normal", 800),
        ("barlow_condensed_extrabold_italic.ttf", "Barlow+Condensed:ital,wght@0,700;0,800;1,800", "italic", 800),
        ("plus_jakarta_sans_medium.ttf", "Plus+Jakarta+Sans:wght@500;600;700", "normal", 500),
        ("plus_jakarta_sans_semibold.ttf", "Plus+Jakarta+Sans:wght@500;600;700", "normal", 600),
        ("plus_jakarta_sans_bold.ttf", "Plus+Jakarta+Sans:wght@500;600;700", "normal", 700),
    ]

    for filename, query, style, weight in specs:
        ttf_url = resolve_google_ttf(query, style, weight)
        data = fetch_bytes(ttf_url)
        if len(data) < 10_000 or data[:4] not in (b"\x00\x01\x00\x00", b"OTTO", b"true"):
            raise RuntimeError(f"Invalid font binary for {filename} ({len(data)} bytes)")
        out_path = os.path.join(FONT_DIR, filename)
        with open(out_path, "wb") as f:
            f.write(data)
        print(f"Saved {filename} ({len(data) / 1024:.1f} KB) from {ttf_url}")


if __name__ == "__main__":
    main()
