"""
產生 Campus Rush 的所有音效與背景音樂。

全部聲音都是這支程式從數學波形(方波、三角波、正弦波、雜訊)合成的,沒有取樣任何外部音檔,
所以版權屬於本專案,不需要標示來源(見 docs/AUDIO_CREDITS.md)。

用法(需要 Python 3 與含 libvorbis 的 ffmpeg):
    python docs/audio/gen_audio.py
輸出到 app/src/main/res/raw/*.ogg(單聲道、32 kHz、Ogg Vorbis)。
同一份程式重跑會得到同樣的波形(雜訊用固定種子)。
"""

import math
import os
import random
import struct
import subprocess
import sys
import tempfile
import wave

SR = 32000
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "res", "raw")

NOTE_INDEX = {"C": 0, "C#": 1, "D": 2, "D#": 3, "E": 4, "F": 5, "F#": 6, "G": 7, "G#": 8, "A": 9, "A#": 10, "B": 11}


def hz(note):
    """'A4' -> 440.0;'F#5'、'Bb3' 也可以。"""
    name, octave = note[:-1], int(note[-1])
    if name.endswith("b"):
        semis = NOTE_INDEX[name[0]] - 1
    else:
        semis = NOTE_INDEX[name]
    midi = (octave + 1) * 12 + semis
    return 440.0 * 2 ** ((midi - 69) / 12)


def poly_blep(t, dt):
    """方波邊緣的抗鋸齒修正,讓高音的方波不會刺耳。"""
    if t < dt:
        t /= dt
        return t + t - t * t - 1.0
    if t > 1.0 - dt:
        t = (t - 1.0) / dt
        return t * t + t + t + 1.0
    return 0.0


def tone(freq, dur, wave="square", duty=0.5, vol=1.0, attack=0.003, decay=None, release=0.02,
         slide_to=None, vibrato=None, noise_rate=None, lowpass=None, seed=1):
    """
    合成一個音。
    freq/slide_to:起始與結束頻率(指數滑音);decay:指數衰減的時間常數(秒),None = 持續;
    vibrato=(速率 Hz, 深度 半音);noise 波形用 noise_rate 決定取樣保持的頻率(越低越「沙」)。
    """
    n = max(1, int(dur * SR))
    out = [0.0] * n
    phase = 0.0
    rng = random.Random(seed)
    held = 0.0
    noise_phase = 1.0
    lp = 0.0
    lp_a = None if lowpass is None else 1.0 - math.exp(-2 * math.pi * lowpass / SR)
    rel_n = max(1, int(release * SR))
    att_n = max(1, int(attack * SR))
    for i in range(n):
        t = i / SR
        f = freq if slide_to is None else freq * (slide_to / freq) ** (i / n)
        if vibrato is not None:
            f *= 2 ** (vibrato[1] * math.sin(2 * math.pi * vibrato[0] * t) / 12)
        dt = f / SR
        if wave == "square":
            v = 1.0 if phase < duty else -1.0
            v += poly_blep(phase, dt)
            v -= poly_blep((phase - duty) % 1.0, dt)
        elif wave == "triangle":
            v = 4.0 * abs(phase - 0.5) - 1.0
        elif wave == "sine":
            v = math.sin(2 * math.pi * phase)
        elif wave == "noise":
            noise_phase += (noise_rate or SR) / SR
            if noise_phase >= 1.0:
                noise_phase -= 1.0
                held = rng.uniform(-1.0, 1.0)
            v = held
        else:
            raise ValueError(wave)
        phase = (phase + dt) % 1.0
        if lp_a is not None:
            lp += lp_a * (v - lp)
            v = lp
        env = 1.0
        if i < att_n:
            env = i / att_n
        if decay is not None:
            env *= math.exp(-t / decay)
        if i > n - rel_n:
            env *= (n - i) / rel_n
        out[i] = v * env * vol
    return out


def silence(dur):
    return [0.0] * int(dur * SR)


def mix(dst, src, at=0.0, gain=1.0, wrap=False):
    """把 src 疊到 dst 的第 at 秒;wrap=True 時超出結尾的部分繞回開頭(循環音樂用)。"""
    start = int(at * SR)
    need = start + len(src)
    if need > len(dst) and not wrap:
        dst.extend([0.0] * (need - len(dst)))
    size = len(dst)
    for i, v in enumerate(src):
        j = start + i
        if wrap:
            j %= size
        dst[j] += v * gain
    return dst


def seq(notes, step, **kw):
    """依序播放一串音;notes 是 (音名或 None, 長度倍數) 的 list,step 是一拍的秒數。"""
    out = []
    t = 0.0
    for note, length in notes:
        if note is not None:
            mix(out, tone(hz(note), step * length, **kw), t)
        t += step * length
    if len(out) < int(t * SR):
        out.extend([0.0] * (int(t * SR) - len(out)))
    return out


def normalize(samples, peak):
    m = max(1e-9, max(abs(v) for v in samples))
    return [v * peak / m for v in samples]


def fade_out(samples, dur=0.01):
    n = min(len(samples), int(dur * SR))
    for k in range(n):
        samples[len(samples) - 1 - k] *= k / n
    return samples


# ---------------------------------------------------------------- 音效

def sfx_tap():
    return tone(1500, 0.035, "square", duty=0.25, decay=0.012, release=0.005)


def sfx_correct():
    s = []
    mix(s, tone(hz("E6"), 0.06, "square", duty=0.25, decay=0.05), 0.0)
    mix(s, tone(hz("B6"), 0.10, "square", duty=0.25, decay=0.06), 0.05)
    return s


def sfx_combo():
    s = []
    for k, n in enumerate(["C6", "E6", "G6", "C7"]):
        mix(s, tone(hz(n), 0.09, "square", duty=0.25, decay=0.06), k * 0.045)
        mix(s, tone(hz(n), 0.12, "triangle", decay=0.08), k * 0.045, 0.6)
    return s


def sfx_wrong():
    s = tone(330, 0.22, "square", duty=0.5, slide_to=150, vibrato=(28, 0.6), release=0.05)
    mix(s, tone(165, 0.22, "square", duty=0.5, slide_to=75, release=0.05), 0.0, 0.5)
    return s


def sfx_miss():
    s = tone(240, 0.22, "sine", slide_to=70, decay=0.1)
    mix(s, tone(0, 0.06, "noise", noise_rate=6000, lowpass=1800, decay=0.02, seed=7), 0.0, 0.5)
    return s


def sfx_bomb():
    s = tone(0, 0.6, "noise", noise_rate=9000, lowpass=1400, decay=0.16, release=0.1, seed=3)
    mix(s, tone(140, 0.45, "sine", slide_to=35, decay=0.15), 0.0, 1.2)
    mix(s, tone(0, 0.05, "noise", noise_rate=20000, decay=0.015, seed=4), 0.0, 0.6)
    return s


def sfx_skill_earned():
    s = []
    for k, n in enumerate(["G5", "C6", "E6", "G6"]):
        mix(s, tone(hz(n), 0.18, "triangle", decay=0.09), k * 0.06)
        mix(s, tone(hz(n) * 2, 0.12, "sine", decay=0.05), k * 0.06 + 0.02, 0.25)
    return s


def sfx_freeze():
    s = []
    for k, n in enumerate(["E7", "B6", "G6", "E6", "B5"]):
        mix(s, tone(hz(n), 0.25, "sine", decay=0.09, vibrato=(18, 0.15)), k * 0.055)
        mix(s, tone(hz(n) * 1.5, 0.15, "sine", decay=0.05), k * 0.055, 0.3)
    mix(s, tone(0, 0.45, "noise", noise_rate=16000, lowpass=6000, decay=0.18, seed=11), 0.0, 0.12)
    return s


def sfx_clear():
    s = tone(0, 0.38, "noise", noise_rate=12000, lowpass=2500, attack=0.15, release=0.15, seed=5)
    mix(s, tone(220, 0.34, "square", duty=0.125, slide_to=1760, attack=0.02, release=0.08), 0.0, 0.35)
    return s


def sfx_level_up():
    return seq([("C5", 1), ("E5", 1), ("G5", 1), ("C6", 3)], 0.085,
               wave="square", duty=0.25, decay=0.18, release=0.04)


def sfx_shuffle():
    return seq([("G5", 1), ("D6", 1), ("G5", 1), ("D6", 1), ("G6", 1.5)], 0.05,
               wave="square", duty=0.125, decay=0.05, release=0.01)


def jingle(melody, bass, step):
    s = seq(melody, step, wave="square", duty=0.25, decay=0.25, release=0.05, vibrato=(6, 0.08))
    mix(s, seq(bass, step, wave="triangle", decay=0.4, release=0.05), 0.0, 0.8)
    return fade_out(s, 0.08)


def sfx_level_clear():
    return jingle(
        [("C5", 1), ("E5", 1), ("G5", 1), ("C6", 2), ("G5", 1), ("C6", 4)],
        [("C3", 3), ("G3", 2), ("C3", 5)],
        0.11,
    )


def sfx_new_record():
    return jingle(
        [("G5", 1), ("G5", 1), ("G5", 1), ("C6", 2), ("E6", 1), ("D6", 1), ("E6", 1), ("G6", 4)],
        [("C3", 3), ("F3", 2), ("G3", 3), ("C3", 4)],
        0.095,
    )


def sfx_game_over():
    s = seq([("G4", 2), ("F#4", 2), ("F4", 2), ("E4", 6)], 0.12,
            wave="square", duty=0.5, decay=0.35, release=0.06, vibrato=(5, 0.15))
    mix(s, seq([("C3", 6), ("C2", 6)], 0.12, wave="triangle", decay=0.5, release=0.06), 0.0, 0.8)
    return fade_out(s, 0.1)


def sfx_star():
    s = tone(hz("E6"), 0.35, "sine", decay=0.12)
    mix(s, tone(hz("E6") * 2.01, 0.25, "sine", decay=0.06), 0.0, 0.35)
    mix(s, tone(hz("E6"), 0.08, "square", duty=0.125, decay=0.03), 0.0, 0.25)
    return s


# 檔名 -> (產生函式, 峰值音量)。峰值決定各音效之間的相對大小:按鈕最小聲,結算音樂最大聲。
SFX = {
    "sfx_tap": (sfx_tap, 0.30),
    "sfx_correct": (sfx_correct, 0.55),
    "sfx_combo": (sfx_combo, 0.60),
    "sfx_wrong": (sfx_wrong, 0.60),
    "sfx_miss": (sfx_miss, 0.70),
    "sfx_bomb": (sfx_bomb, 0.85),
    "sfx_skill_earned": (sfx_skill_earned, 0.60),
    "sfx_freeze": (sfx_freeze, 0.65),
    "sfx_clear": (sfx_clear, 0.65),
    "sfx_level_up": (sfx_level_up, 0.60),
    "sfx_shuffle": (sfx_shuffle, 0.50),
    "sfx_level_clear": (sfx_level_clear, 0.75),
    "sfx_new_record": (sfx_new_record, 0.75),
    "sfx_game_over": (sfx_game_over, 0.70),
    "sfx_star": (sfx_star, 0.60),
}


# ---------------------------------------------------------------- 背景音樂

BPM = 132
EIGHTH = 60 / BPM / 2

# 每小節一個和弦(根音, 和弦組成音)。A 段 I-vi-IV-V 兩次,B 段轉一下再回到 C。
CHORDS = [
    ("C", ["C", "E", "G"]), ("A", ["A", "C", "E"]), ("F", ["F", "A", "C"]), ("G", ["G", "B", "D"]),
    ("C", ["C", "E", "G"]), ("A", ["A", "C", "E"]), ("F", ["F", "A", "C"]), ("G", ["G", "B", "D"]),
    ("F", ["F", "A", "C"]), ("G", ["G", "B", "D"]), ("E", ["E", "G", "B"]), ("A", ["A", "C", "E"]),
    ("D", ["D", "F", "A"]), ("G", ["G", "B", "D"]), ("C", ["C", "E", "G"]), ("G", ["G", "B", "D"]),
]

# 主旋律:每小節 8 個八分音符。
MELODY = [
    [("E5", 2), ("G5", 2), ("C6", 2), ("B5", 1), ("A5", 1)],
    [("A5", 3), ("G5", 1), ("E5", 2), ("C5", 2)],
    [("F5", 2), ("A5", 2), ("C6", 2), ("A5", 2)],
    [("B5", 3), ("A5", 1), ("G5", 4)],
    [("E5", 2), ("G5", 2), ("C6", 2), ("D6", 1), ("E6", 1)],
    [("C6", 3), ("B5", 1), ("A5", 2), ("E5", 2)],
    [("F5", 1), ("G5", 1), ("A5", 2), ("C6", 2), ("A5", 2)],
    [("G5", 6), (None, 2)],
    [("A5", 2), ("A5", 1), ("G5", 1), ("F5", 2), ("A5", 2)],
    [("B5", 2), ("B5", 1), ("A5", 1), ("G5", 2), ("B5", 2)],
    [("G5", 2), ("E5", 2), ("B5", 3), ("G5", 1)],
    [("A5", 6), (None, 2)],
    [("F5", 2), ("A5", 2), ("D6", 2), ("C6", 2)],
    [("B5", 2), ("D6", 2), ("G5", 2), ("B5", 2)],
    [("C6", 4), ("G5", 2), ("E5", 2)],
    [("D5", 2), ("G5", 2), ("B5", 2), ("D6", 2)],
]


def music_loop():
    bars = len(CHORDS)
    total = int(bars * 8 * EIGHTH * SR)
    out = [0.0] * total
    bar_len = 8 * EIGHTH
    for b, (root, chord) in enumerate(CHORDS):
        t0 = b * bar_len
        # 貝斯:根音八分音符,高低八度交替。
        for k in range(8):
            note = root + ("2" if k % 2 == 0 else "3")
            mix(out, tone(hz(note), EIGHTH * 0.9, "triangle", decay=0.25, release=0.02), t0 + k * EIGHTH, 0.40, wrap=True)
        # 琶音:和弦音往上爬,很小聲墊底。
        arp = [chord[0] + "4", chord[1] + "4", chord[2] + "4", chord[0] + "5"]
        for k in range(8):
            mix(out, tone(hz(arp[k % 4]), EIGHTH * 0.8, "square", duty=0.125, decay=0.08, release=0.02),
                t0 + k * EIGHTH, 0.10, wrap=True)
        # 鼓:1、3 拍大鼓,2、4 拍小鼓,反拍 hi-hat。
        for beat in range(4):
            bt = t0 + beat * 2 * EIGHTH
            if beat % 2 == 0:
                mix(out, tone(150, 0.14, "sine", slide_to=45, decay=0.05), bt, 0.45, wrap=True)
            else:
                mix(out, tone(0, 0.12, "noise", noise_rate=14000, lowpass=4500, decay=0.04, seed=b * 4 + beat),
                    bt, 0.16, wrap=True)
            mix(out, tone(0, 0.04, "noise", noise_rate=24000, decay=0.012, seed=100 + b * 4 + beat),
                bt + EIGHTH, 0.07, wrap=True)
        # 主旋律
        t = t0
        for note, length in MELODY[b]:
            if note is not None:
                mix(out, tone(hz(note), EIGHTH * length * 0.88, "square", duty=0.5, decay=0.6, release=0.03,
                              vibrato=(5.5, 0.1)), t, 0.20, wrap=True)
            t += EIGHTH * length
    return out


# ---------------------------------------------------------------- 輸出

def write_ogg(name, samples, quality):
    os.makedirs(OUT_DIR, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        wav_path = os.path.join(tmp, name + ".wav")
        with wave.open(wav_path, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))
        out_path = os.path.join(OUT_DIR, name + ".ogg")
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path, "-c:a", "libvorbis", "-q:a", str(quality),
             "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", out_path],
            check=True,
        )
    print(f"{name}.ogg  {len(samples) / SR:.2f}s  {os.path.getsize(out_path) / 1024:.1f} KiB")


def main():
    only = set(sys.argv[1:])
    for name, (fn, peak) in SFX.items():
        if only and name not in only:
            continue
        write_ogg(name, fade_out(normalize(fn(), peak), 0.005), quality=3)
    if not only or "music_loop" in only:
        write_ogg("music_loop", normalize(music_loop(), 0.70), quality=1)


if __name__ == "__main__":
    main()
