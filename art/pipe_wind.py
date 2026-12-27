"""Rebuild the six original mono air-column effects with Python, NumPy, SciPy and FFmpeg.

Run python3 art/pipe_wind.py from the repository root. Only seeded noise excites
the resonances. No sampled recordings, synthesizer oscillators or note sequences.
"""
from pathlib import Path
import subprocess

import numpy as np
from scipy import signal
from scipy.interpolate import PchipInterpolator

RATE = 44100
OUT = Path('src/main/resources/assets/alkimicraft/sounds/wind_organ')


def gust(seed, seconds, bore, gale):
    rng = np.random.default_rng(seed)
    t = np.arange(round(seconds * RATE)) / RATE

    def drift(hz):
        knots = np.linspace(0, seconds, 2 + round(hz * seconds))
        return PchipInterpolator(knots, rng.uniform(-1, 1, len(knots)))(t)

    def unit(x):
        return x / np.std(x)

    def air(low, high):
        sos = signal.butter(2, [low, high], btype='bandpass', fs=RATE, output='sos')
        return unit(signal.sosfilt(sos, rng.standard_normal(len(t))))

    def hollow(center, q):
        # Crossfade a turbulent jet between slightly detuned cavity modes.
        jet = rng.standard_normal(len(t))
        shift = drift(2.6 if gale else 1.3)
        out = 0
        for side in (-1, 1):
            b, a = signal.iirpeak(center * (1 + side * .023), q, fs=RATE)
            out += signal.lfilter(b, a, jet) * (.65 + .35 * side * shift)
        return unit(out)

    pressure = .79 + .20 * drift(.95) + .13 * drift(3.7) + .05 * drift(13)
    # Windswept rim, a softer chiff and silt moving across the mouth.
    hiss = .24 * air(250, 1550) + .12 * air(1550, 6600) * (1 + .43 * drift(6))
    flutter = .84 + .19 * drift(4.8) + .07 * drift(16)
    body = (hollow(bore, 32) + .45 * hollow(2.91 * bore, 19) * flutter
            + .20 * hollow(4.77 * bore, 11))
    if gale:
        # Neighbouring mouths catch the same front with different response times.
        body += .88 * hollow(.69 * bore, 17) * (1 + .43 * drift(1.4))
        body += .62 * hollow(1.23 * bore, 24) * (1 + .38 * drift(2.2))
        body += .60 * air(65, 380)
        hiss *= 1.9
    x = pressure * (hiss + .40 * air(75, 550) + body * pressure)
    rise = .52 if gale else .69
    fade = np.minimum(1, np.minimum(t / rise, (seconds - t) / .89))
    x *= .5 - .5 * np.cos(np.pi * fade)
    return .39 * np.tanh(unit(x) * (.308 if gale else .265))


def write_ogg(name, samples):
    encoded = subprocess.run([
        'ffmpeg', '-loglevel', 'error', '-f', 'f32le', '-ar', str(RATE), '-ac', '1',
        '-i', '-', '-map_metadata', '-1', '-c:a', 'libvorbis', '-q:a', '5',
        '-fflags', '+bitexact', '-flags:a', '+bitexact', '-f', 'ogg', '-'
    ], input=samples.astype('<f4').tobytes(), stdout=subprocess.PIPE, check=True)
    (OUT / (name + '.ogg')).write_bytes(encoded.stdout)


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    for i, (seconds, bore) in enumerate([(3.46, 211), (3.17, 165), (3.62, 186)], 1):
        write_ogg(f'breath{i}', gust(3120 + i, seconds, bore, False))
    for i, (seconds, bore) in enumerate([(3.81, 163), (3.57, 147), (3.26, 194)], 1):
        write_ogg(f'gale{i}', gust(8120 + i, seconds, bore, True))
