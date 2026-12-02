import math
import os
import random
import struct
import wave

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW_DIR = os.path.join(ROOT, "app", "src", "main", "res", "raw")
SR = 22050


def write_wav(path, samples):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    peak = max(1e-6, max(abs(x) for x in samples))
    gain = 0.88 / peak if peak > 0.88 else 1.0
    pcm = bytearray()
    for s in samples:
        v = max(-1.0, min(1.0, s * gain))
        pcm.extend(struct.pack("<h", int(round(v * 32767.0))))
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(bytes(pcm))
    print(f"Wrote {path} ({len(samples) / SR:.2f}s, {os.path.getsize(path) / 1024:.1f} KB)")


def biquad_bandpass_coeffs(fc, q):
    w0 = 2.0 * math.pi * max(40.0, min(SR * 0.45, fc)) / SR
    alpha = math.sin(w0) / (2.0 * max(0.2, q))
    cosw = math.cos(w0)
    b0 = alpha
    b1 = 0.0
    b2 = -alpha
    a0 = 1.0 + alpha
    a1 = -2.0 * cosw
    a2 = 1.0 - alpha
    return (b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)


def generate_fire_sfx():
    rng = random.Random(4201)
    dur = 2.25
    n = int(SR * dur)
    out = [0.0] * n

    # State variables for low-rumble, swept whoosh, and mid-air hiss filters
    lp_rumble = 0.0
    lp_rumble2 = 0.0
    svf_low = 0.0
    svf_band = 0.0
    hp_prev_in = 0.0
    hp_prev_out = 0.0

    # Pre-schedule crisp wood/ember crackle impulses
    crackles = []
    t_c = 0.06
    while t_c < dur - 0.18:
        idx = int(t_c * SR)
        amp = rng.uniform(0.22, 0.58)
        freq = rng.uniform(2100.0, 5600.0)
        decay = rng.uniform(320.0, 750.0)
        crackles.append((idx, amp, freq, decay))
        t_c += rng.uniform(0.035, 0.11)

    for i in range(n):
        t = i / SR
        wn = rng.uniform(-1.0, 1.0)

        # Overall fire envelope: punchy ignition burst -> roaring body -> smooth tail
        if t < 0.08:
            env = (t / 0.08) ** 0.6
        elif t < 0.42:
            env = 1.0 - 0.25 * ((t - 0.08) / 0.34)
        elif t < 1.85:
            env = 0.75
        else:
            env = 0.75 * max(0.0, 1.0 - (t - 1.85) / (dur - 1.85)) ** 1.6

        # Flame tongue flutter modulation
        flutter = 1.0 + 0.28 * math.sin(2.0 * math.pi * 7.8 * t) + 0.18 * math.sin(2.0 * math.pi * 13.4 * t + 1.1)

        # 1. Deep roaring flame turbulence (70-260 Hz)
        lp_rumble += 0.048 * (wn - lp_rumble)
        lp_rumble2 += 0.048 * (lp_rumble - lp_rumble2)
        rumble = lp_rumble2 * 2.4 * flutter

        # 2. Initial fireball ignition WHOOSH (swept resonant band-pass 130 -> 680 -> 240 Hz)
        if t < 0.55:
            if t < 0.16:
                fc = 130.0 + 550.0 * (t / 0.16)
            else:
                fc = 680.0 - 440.0 * ((t - 0.16) / 0.39)
            whoosh_env = math.sin(math.pi * (t / 0.55)) ** 0.8
        else:
            fc = 240.0 + 60.0 * math.sin(2.0 * math.pi * 4.5 * t)
            whoosh_env = 0.28

        f_svf = 2.0 * math.sin(math.pi * min(0.42, fc / SR))
        q_svf = 0.55
        svf_low += f_svf * svf_band
        svf_high = wn - svf_low - q_svf * svf_band
        svf_band += f_svf * svf_high
        whoosh = svf_band * 0.95 * whoosh_env

        # 3. High-frequency air rush hiss
        hp_out = 0.86 * (hp_prev_out + wn - hp_prev_in)
        hp_prev_in = wn
        hp_prev_out = hp_out
        hiss = hp_out * 0.11 * flutter

        out[i] = env * (rumble + whoosh + hiss)

    # Overlay crisp fire crackles & pops
    for (start_idx, amp, freq, decay) in crackles:
        length = min(int(SR * 0.018), n - start_idx)
        for k in range(length):
            dt = k / SR
            burst = amp * math.exp(-decay * dt) * math.sin(2.0 * math.pi * freq * dt + 0.5 * math.sin(900.0 * dt))
            out[start_idx + k] += burst

    write_wav(os.path.join(RAW_DIR, "sfx_fire.wav"), out)


def generate_cat_roar_sfx():
    """
    Synthesizes an expressive, fierce cat power battle-cry ("MRREEEAAOOWWRR!") using a
    growl-modulated glottal pulse train and 3 moving feline vocal-tract formant resonators.
    """
    rng = random.Random(777)
    dur = 1.42
    n = int(SR * dur)
    out = [0.0] * n

    phase = 0.0
    # 3 biquad formant filter states: [x1, x2, y1, y2]
    f_states = [[0.0, 0.0, 0.0, 0.0] for _ in range(3)]
    coeffs = [(0.0, 0.0, 0.0, 0.0, 0.0)] * 3

    hiss_lp = 0.0

    for i in range(n):
        t = i / SR

        # Amplitude envelope of the cat scream
        if t < 0.045:
            env = (t / 0.045) ** 0.7
        elif t < 0.88:
            env = 1.0 - 0.08 * ((t - 0.045) / 0.835)
        else:
            env = 0.92 * max(0.0, 1.0 - (t - 0.88) / (dur - 0.88)) ** 1.7

        # Pitch contour f0(t): fierce upward launch -> high feline wail -> classic yowl drop
        if t < 0.18:
            u = t / 0.18
            f0 = 420.0 + 430.0 * (1.0 - (1.0 - u) ** 2.2)
        elif t < 0.74:
            u = (t - 0.18) / 0.56
            f0 = 850.0 + 45.0 * math.sin(math.pi * u) - 90.0 * u
        else:
            u = (t - 0.74) / (dur - 0.74)
            f0 = 760.0 - 395.0 * (u ** 0.85)

        # Natural feline vibrato + fierce throat growl/rasp modulation
        vibrato = 20.0 * math.sin(2.0 * math.pi * 12.2 * t) * min(1.0, t / 0.2)
        growl_fm = 26.0 * math.sin(2.0 * math.pi * 64.0 * t) * (0.85 if t < 0.85 else 0.45)
        jitter = rng.uniform(-4.5, 4.5)
        inst_f0 = max(180.0, f0 + vibrato + growl_fm + jitter)

        phase = (phase + inst_f0 / SR) % 1.0

        # Asymmetric glottal pulse source rich in feline harmonics + breathiness
        if phase < 0.42:
            glottal = 0.5 * (1.0 - math.cos(math.pi * phase / 0.42))
        elif phase < 0.58:
            glottal = math.cos(0.5 * math.pi * (phase - 0.42) / 0.16)
        else:
            glottal = 0.0
        glottal = (glottal - 0.28) * (1.0 + 0.24 * math.sin(2.0 * math.pi * 64.0 * t))
        glottal += rng.uniform(-0.14, 0.14)

        # Update moving feline vowel formants ("M-R-EE-AA-OO-WW") every 32 samples
        if i % 32 == 0:
            if t < 0.22:
                m = t / 0.22
                f1 = 560.0 + 880.0 * m
                f2 = 1580.0 + 980.0 * m
                f3 = 3450.0 + 650.0 * m
            elif t < 0.78:
                m = (t - 0.22) / 0.56
                f1 = 1440.0 - 180.0 * m
                f2 = 2560.0 - 320.0 * m
                f3 = 4100.0 - 250.0 * m
            else:
                m = (t - 0.78) / (dur - 0.78)
                f1 = 1260.0 - 660.0 * m
                f2 = 2240.0 - 1020.0 * m
                f3 = 3850.0 - 600.0 * m

            coeffs[0] = biquad_bandpass_coeffs(f1, 4.2)
            coeffs[1] = biquad_bandpass_coeffs(f2, 5.5)
            coeffs[2] = biquad_bandpass_coeffs(f3, 6.5)

        gains = (1.0, 0.78, 0.36)
        voiced = 0.0
        for idx_f in range(3):
            b0, b1, b2, a1, a2 = coeffs[idx_f]
            st = f_states[idx_f]
            y = b0 * glottal + b1 * st[0] + b2 * st[1] - a1 * st[2] - a2 * st[3]
            st[1] = st[0]
            st[0] = glottal
            st[3] = st[2]
            st[2] = y
            voiced += y * gains[idx_f]

        # Fierce feline hiss/exertion burst at start of cry (0.00 - 0.16s)
        hiss = 0.0
        if t < 0.16:
            wn = rng.uniform(-1.0, 1.0)
            hiss_lp += 0.32 * (wn - hiss_lp)
            hp_hiss = wn - hiss_lp
            hiss = hp_hiss * 0.42 * math.sin(math.pi * (t / 0.16))

        # Soft warm saturation for vocal punch
        sample = math.tanh(2.1 * (voiced * 1.45 + hiss)) * env
        out[i] = sample

    write_wav(os.path.join(RAW_DIR, "sfx_cat_roar.wav"), out)


def generate_bell_ting_sfx():
    """
    Synthesizes a bright, crisp metallic bell "ting!" sound for workout checklist completion
    using harmonic + classic inharmonic bell partials, subtle dual-mode shimmer, and a clean strike.
    """
    dur = 0.78
    n = int(SR * dur)
    out = [0.0] * n

    # Classic bright bell partials: (freq_hz, amplitude, decay_rate_per_sec)
    partials = [
        (1046.5, 0.24, 5.4),    # C6 warm hum body
        (2093.0, 0.92, 4.6),    # C7 primary ringing "ting!"
        (2095.2, 0.36, 4.9),    # Slight detuned twin mode for real bell shimmer
        (3136.0, 0.42, 7.2),    # G7 bright harmonic overtone
        (4186.0, 0.28, 10.5),   # C8 sparkle octave
        (5768.0, 0.20, 17.5),   # Inharmonic bell metallic ping (~2.756x)
        (8372.0, 0.11, 34.0),   # Crisp high metallic strike sheen
    ]

    for i in range(n):
        t = i / SR
        # Ultra-clean fast strike attack (1.4 ms) + soft end fade-out
        attack = 1.0 - math.exp(-t / 0.0014)
        tail_fade = 1.0 if t < (dur - 0.06) else max(0.0, (dur - t) / 0.06)

        val = 0.0
        for freq, amp, decay in partials:
            val += amp * math.exp(-decay * t) * math.sin(2.0 * math.pi * freq * t)

        # Tiny metallic striker impact ping at t = 0..0.008s
        if t < 0.008:
            strike = 0.32 * math.exp(-520.0 * t) * math.sin(2.0 * math.pi * 6450.0 * t)
            val += strike

        out[i] = val * attack * tail_fade

    write_wav(os.path.join(RAW_DIR, "sfx_bell_ting.wav"), out)


def main():
    generate_fire_sfx()
    generate_cat_roar_sfx()
    generate_bell_ting_sfx()


if __name__ == "__main__":
    main()
