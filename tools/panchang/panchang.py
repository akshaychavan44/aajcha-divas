"""Panchang calculations for Maharashtra (Mumbai, Asia/Kolkata).

Everything is derived from actual Sun and Moon positions. A tithi is a 12-degree
step of the Moon-Sun elongation; the tithi of a day is the one present at sunrise.
Months are amanta (new moon to new moon), as used in Maharashtra.

Times are ephem dates: days in UT, held as floats.
"""
import bisect
import datetime as dt
import math

import ephem

LAT, LON = "19.0760", "72.8777"
IST = 5.5 / 24
MIN = 1 / 1440
MUHURTA = 48 * MIN
GHATI = 24 * MIN
SYNODIC = 29.530588853

EKADASHI, PURNIMA, AMAVASYA = 10, 14, 29  # zero-based tithi within the month


def _ecl_lon(body, t):
    body.compute(t, epoch=t)
    eq = ephem.Equatorial(body.g_ra, body.g_dec, epoch=t)
    return math.degrees(ephem.Ecliptic(eq, epoch=t).lon)


def sun_lon(t):
    return _ecl_lon(ephem.Sun(), t)


def moon_lon(t):
    return _ecl_lon(ephem.Moon(), t)


def elongation(t):
    return (moon_lon(t) - sun_lon(t)) % 360


def ayanamsa(t):
    """Lahiri (Chitrapaksha) ayanamsa in degrees."""
    c = (t - float(ephem.Date("2000/1/1 12:00"))) / 36525
    return 23.857092 + 1.396971 * c + 0.000308 * c * c


def sidereal_sun(t):
    return (sun_lon(t) - ayanamsa(t)) % 360


def nakshatra(t):
    return int(((moon_lon(t) - ayanamsa(t)) % 360) / (360 / 27))


def ist_midnight(day):
    return float(ephem.Date(day.strftime("%Y/%m/%d"))) - IST


def to_ist(t):
    base = dt.datetime(1899, 12, 31, 12) + dt.timedelta(days=t + IST)
    return base


def _solve(target, guess):
    """Time near `guess` at which the elongation equals `target` degrees."""
    t = guess
    for _ in range(12):
        diff = (target - elongation(t) + 180) % 360 - 180
        t += diff * SYNODIC / 360
        if abs(diff) < 1e-6:
            break
    return t


class Panchang:
    def __init__(self, first, last):
        """Covers first..last inclusive, with padding for edge-of-range rules."""
        self.first, self.last = first, last
        start, end = first - dt.timedelta(days=75), last + dt.timedelta(days=75)
        self.days = [start + dt.timedelta(days=i) for i in range((end - start).days + 1)]
        self.sunrise, self.sunset = {}, {}
        obs = ephem.Observer()
        obs.lat, obs.lon, obs.pressure, obs.horizon = LAT, LON, 0, "-0:34"
        for d in self.days:
            obs.date = ist_midnight(d)
            self.sunrise[d] = float(obs.next_rising(ephem.Sun()))
            self.sunset[d] = float(obs.next_setting(ephem.Sun()))
        self._obs = obs

        # Start on a new moon so that index % 30 is the tithi number.
        t0 = ist_midnight(start)
        t = _solve(0, t0 - elongation(t0) * SYNODIC / 360)
        self.starts = [t]
        while t < ist_midnight(end) + 2:
            t = _solve(len(self.starts) % 30 * 12, t + SYNODIC / 30)
            self.starts.append(t)

        self.lunations = []  # (month 0=Chaitra, is_adhik)
        for j in range((len(self.starts) - 1) // 30):
            a = int(sidereal_sun(self.starts[30 * j]) // 30)
            b = int(sidereal_sun(self.starts[30 * j + 30]) // 30)
            if (b - a) % 12 > 1:
                raise ValueError("kshaya month needs explicit handling")
            self.lunations.append(((a + 1) % 12, a == b))

    # --- basic lookups -------------------------------------------------
    def tithi_index(self, t):
        return bisect.bisect_right(self.starts, t) - 1

    def day_tithi(self, d):
        return self.tithi_index(self.sunrise[d])

    def month(self, index):
        return self.lunations[index // 30]

    def day_containing(self, t):
        """The panchang day (sunrise to sunrise) that contains t."""
        d = to_ist(t).date()
        return d if t >= self.sunrise[d] else d - dt.timedelta(days=1)

    def moonrise(self, d):
        self._obs.date = self.sunrise[d]
        return float(self._obs.next_rising(ephem.Moon()))

    # --- windows of the day used by festival rules ---------------------
    def window(self, name, d):
        sr, ss = self.sunrise[d], self.sunset[d]
        nsr = self.sunrise[d + dt.timedelta(days=1)]
        part = (ss - sr) / 5
        if name == "sunrise":
            return sr, sr
        if name == "sunrise3m":  # must last three muhurtas after sunrise
            return sr + 3 * MUHURTA, sr + 3 * MUHURTA
        if name == "madhyahna":
            return sr + 2 * part, sr + 3 * part
        if name == "aparahna":
            return sr + 3 * part, sr + 4 * part
        if name == "pradosh":
            return ss, ss + (nsr - ss) / 5
        if name == "nishita":
            mid, half = (ss + nsr) / 2, (nsr - ss) / 30
            return mid - half, mid + half
        if name == "arunodaya":
            return sr - 2 * MUHURTA, sr
        if name == "moonrise":
            m = self.moonrise(d)
            return m, m
        raise KeyError(name)

    def pick(self, index, window, both="first", neither="first"):
        """Day on which tithi `index` covers the window."""
        s, e = self.starts[index], self.starts[index + 1]
        base = self.day_containing(s)
        cand = [base + dt.timedelta(days=i) for i in (-1, 0, 1, 2)]
        hits = []
        for d in cand:
            a, b = self.window(window, d)
            # A brush with the window does not count: require a ghati, or half a short window.
            if min(b, e) - max(a, s) >= min(GHATI, (b - a) / 2) and a < e and b >= s:
                hits.append(d)
        if hits:
            return hits[0] if both == "first" else hits[-1]
        return base if neither == "first" else base + dt.timedelta(days=1)

    # --- Ekadashi ------------------------------------------------------
    def ekadashi(self, index):
        """(smarta_day, bhagwat_day) for the Ekadashi tithi at `index`.

        Follows the Dharmasindhu case table. `index` is a position in
        self.starts, never a fixed number of days from the previous one.
        """
        one = dt.timedelta(days=1)
        s, e = self.starts[index], self.starts[index + 1]
        dvadashi_end = self.starts[index + 2]
        at_sunrise = [d for d in (self.day_containing(s) + one * i for i in range(3))
                      if s <= self.sunrise[d] < e]
        if not at_sunrise:  # kshaya: begins after one sunrise, over before the next
            d = self.day_containing(s)
            return d, d + one
        day = at_sunrise[0]
        if len(at_sunrise) == 2:  # vriddhi: present at two sunrises
            dvadashi_next = dvadashi_end > self.sunrise[day + 2 * one]
            return (day + one if dvadashi_next else day), day + one
        # If Dvadashi is lost before the following sunrise the fast could not be
        # broken on it, so householders fast a day earlier.
        smarta = day if dvadashi_end > self.sunrise[day + one] else day - one
        pierced = s > self.sunrise[day] - 2 * MUHURTA  # Dashami touches arunodaya
        long_dvadashi = dvadashi_end > self.sunrise[day + 2 * one]
        return smarta, (day + one if pierced or long_dvadashi else day)
