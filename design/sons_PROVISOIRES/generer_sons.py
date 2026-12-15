#!/usr/bin/env python3
"""Génère les effets sonores PROVISOIRES de Shine Roulettinette (synthèse pure, aucun échantillon externe).
Sortie : .ogg mono 44,1 kHz dans assets/shine_roulettinette/sounds/sfx/.
Pour remplacer un son : dépose ton propre .ogg mono avec le même nom."""
import numpy as np, subprocess, os, sys, tempfile
from scipy.io import wavfile
from scipy.signal import butter, lfilter

SR = 44100
OUT = sys.argv[1] if len(sys.argv) > 1 else "sfx_out"
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)

def T(d): return np.arange(int(SR * d)) / SR
def lp(x, f, n=2): b, a = butter(n, f / (SR / 2), 'low'); return lfilter(b, a, x)
def hp(x, f, n=2): b, a = butter(n, f / (SR / 2), 'high'); return lfilter(b, a, x)
def fade(x, a=0.004, r=0.02):
    x = x.copy(); na, nr = int(SR * a), int(SR * r)
    if na: x[:na] *= np.linspace(0, 1, na)
    if nr: x[-nr:] *= np.linspace(1, 0, nr)
    return x
def pad(x, d): 
    n = int(SR * d); return np.pad(x, (0, max(0, n - len(x))))[:n] if n else x
def mix(*parts, dur=None):
    n = max(int(SR * (o + len(x) / SR)) for x, o in parts) if dur is None else int(SR * dur)
    out = np.zeros(n)
    for x, o in parts:
        s = int(SR * o); e = min(n, s + len(x)); out[s:e] += x[:e - s]
    return out
def sine(f, d, ph=0): return np.sin(2 * np.pi * f * T(d) + ph)
def saw(f, d): return lp(2 * ((f * T(d)) % 1) - 1, 4200)
def tri(f, d): return 2 * np.abs(2 * ((f * T(d)) % 1) - 1) - 1
def bell(f, d, amp=1.0, decay=5.0):
    t = T(d); x = np.zeros_like(t)
    for k, a in ((1, 1), (2.01, .45), (2.76, .35), (4.07, .18), (5.4, .1)):
        x += a * np.sin(2 * np.pi * f * k * t) * np.exp(-t * decay * (0.6 + 0.4 * k))
    return amp * x * 0.5
def noise(d): return rng.uniform(-1, 1, int(SR * d))
def chirp(f0, f1, d, wob=0, wf=6):
    t = T(d); f = f0 + (f1 - f0) * (t / d) ** 1.0
    f = f * (1 + wob * np.sin(2 * np.pi * wf * t))
    return np.sin(2 * np.pi * np.cumsum(f) / SR)
def boom(d=0.6, f=70):
    t = T(d); return np.sin(2 * np.pi * (f * (1 + 1.2 * np.exp(-t * 14))) * t) * np.exp(-t * 6)
def save(name, x, gain=0.85):
    x = np.nan_to_num(x); pk = np.max(np.abs(x)) or 1
    x = fade(x / pk * gain)
    path = os.path.join(OUT, name + ".ogg")
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wavfile.write(tmp.name, SR, (x * 32767).astype(np.int16))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name, "-ac", "1", "-ar", str(SR),
                    "-c:a", "libvorbis", "-q:a", "5", path], check=True)
    os.unlink(tmp.name)
    print(f"{name:14s} {len(x)/SR:4.2f}s")

N = {'C4':261.63,'D4':293.66,'E4':329.63,'F4':349.23,'G4':392.0,'A4':440.0,'B4':493.88,'C5':523.25,'D5':587.33,'E5':659.25,
     'F5':698.46,'G5':783.99,'A5':880.0,'B5':987.77,'C6':1046.5,'E6':1318.5,'G6':1568.0,'Fs4':369.99,'Eb4':311.13,'A3':220.0,'C3':130.81}

# --- roulette -----------------------------------------------------------------
t = T(.06); save("tick", np.sin(2*np.pi*1900*t)*np.exp(-t*160) + .35*hp(noise(.06),2500)*np.exp(-t*220))
t = T(.24); save("countdown", (np.sin(2*np.pi*880*t) + .3*np.sin(2*np.pi*1760*t))*np.exp(-t*9)*np.minimum(1, t*400))
save("announce", mix((bell(N['E5'], .5, decay=7), 0), (bell(N['A5'], .6, decay=6), .16), (bell(N['E6'], .8, decay=5), .34)))
n = noise(1.0); env = np.linspace(0, 1, len(n))**2
save("spin_start", mix((lp(n, 3500)*env*.6, 0), (chirp(160, 1400, 1.0)*env*.5, 0), (boom(.5, 110)*.6, .0)))
save("slowdown", mix((chirp(950, 230, 1.5, wob=.03, wf=7)*np.linspace(1, .2, int(SR*1.5))*.55, 0),
                      *[(bell(900-i*55, .25, decay=14)*.35, i*.16 + .05) for i in range(8)]))
save("select", mix(*[(bell(N[k], 1.1, decay=4.5), i*.085) for i, k in enumerate(['C5','E5','G5','C6'])], (boom(.5, 90)*.7, 0)))
spark = [(bell(rng.uniform(1800, 4200), .35, decay=12)*rng.uniform(.25, .6), rng.uniform(0, .9)) for _ in range(16)]
save("reveal", mix(*spark, (chirp(500, 2600, .55)*np.linspace(0, 1, int(SR*.55))*.35, 0), (boom(.6, 80)*.8, 0)))

# --- un stinger par niveau ------------------------------------------------------
# 1 FACILE : doux, majeur
save("level_1", mix((bell(N['G5'], 1.0, decay=5), 0), (bell(N['C6'], 1.3, decay=4), .18)))
# 2 MODÉRÉ : arpège vif
save("level_2", mix(*[(bell(N[k], .9, decay=6)*.9, i*.09) for i, k in enumerate(['C5','E5','G5','B5'])]))
# 3 DIFFICILE : accord de cuivres, tension
save("level_3", mix(*[(saw(N[k], 1.1)*np.exp(-T(1.1)*2.8)*np.minimum(1, T(1.1)*60), 0) for k in ('D4','Fs4','A4')],
                    (boom(.5, 85)*.9, 0), (hp(noise(.12), 1800)*np.exp(-T(.12)*40)*.4, 0)))
# 4 EXTRÊME : mineur diminué, chute de hauteur, gros coup
t = T(1.4); fall = 1 - .18*(t/1.4)
save("level_4", mix(*[(np.sin(2*np.pi*np.cumsum(N[k]*fall)/SR)*np.exp(-t*2.2)*.5 + .3*saw(N[k]*.5, 1.4)*np.exp(-t*2.5), 0) for k in ('A3','C4','Eb4')],
                    (boom(.9, 62)*1.1, 0)))
# 5 CHAOS : cluster dissonant + bruit + gros boom
t = T(1.8); cl = sum(np.tanh(2.5*saw(f, 1.8)) for f in (110, 116.5, 164.8, 174.6, 233))
save("level_5", mix((cl*np.exp(-t*1.6)*.35, 0), (lp(noise(1.8), 2500)*np.exp(-t*3)*.5, 0), (boom(1.2, 50)*1.2, 0),
                    (hp(noise(.25), 3000)*np.exp(-T(.25)*18)*.6, .0)))
# CHAOS spécial : sirène déformée + glitchs + boom
t = T(2.4); sir = np.sin(2*np.pi*np.cumsum(780 + 320*np.sign(np.sin(2*np.pi*2.2*t))*np.abs(np.sin(2*np.pi*1.1*t)))/SR)
gl = np.where((np.floor(t*18) % 3) == 0, 1.0, 0.25)
save("chaos", mix((np.tanh(3.2*sir)*gl*np.minimum(1, t*4)*np.exp(-t*.55)*.55, 0), (boom(1.4, 48)*1.2, 0),
                  (boom(1.0, 55)*.9, .55), (hp(noise(.3), 2000)*np.exp(-T(.3)*12)*.5, .0), (hp(noise(.3), 2500)*np.exp(-T(.3)*12)*.5, 1.1)))

# --- événements ----------------------------------------------------------------
save("levelup", mix(*[(bell(N[k], 1.0, decay=5)*.9, i*.1) for i, k in enumerate(['C5','E5','G5','C6','E6'])]))
save("start", mix(*[(bell(N[k], .9, decay=5), i*.11) for i, k in enumerate(['C5','G5','C6','G6'])], (boom(.4, 100)*.5, 0)))
t = T(.9); save("pause", mix(*[(tri(N[k], .5)*np.exp(-T(.5)*5)*.8, i*.2) for i, k in enumerate(['G4','E4','C4'])]))
