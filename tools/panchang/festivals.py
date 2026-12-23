"""Ekadashi names and Maharashtra festival rules."""
import datetime as dt

from panchang import AMAVASYA, EKADASHI, PURNIMA, ist_midnight, nakshatra, sidereal_sun, to_ist

ONE = dt.timedelta(days=1)
(CHAITRA, VAISHAKH, JYESHTHA, ASHADH, SHRAVAN, BHADRAPAD, ASHWIN, KARTIK,
 MARGASHIRSHA, PAUSH, MAGH, PHALGUN) = range(12)

EKADASHI_NAMES = {  # month: (shukla, krishna), amanta months
    CHAITRA: ("कामदा एकादशी", "वरूथिनी एकादशी"),
    VAISHAKH: ("मोहिनी एकादशी", "अपरा एकादशी"),
    JYESHTHA: ("निर्जला एकादशी", "योगिनी एकादशी"),
    ASHADH: ("आषाढी एकादशी", "कामिका एकादशी"),
    SHRAVAN: ("पुत्रदा एकादशी", "अजा एकादशी"),
    BHADRAPAD: ("परिवर्तिनी एकादशी", "इंदिरा एकादशी"),
    ASHWIN: ("पाशांकुशा एकादशी", "रमा एकादशी"),
    KARTIK: ("कार्तिकी एकादशी", "उत्पत्ती एकादशी"),
    MARGASHIRSHA: ("मोक्षदा एकादशी", "सफला एकादशी"),
    PAUSH: ("पुत्रदा एकादशी", "षट्‌तिला एकादशी"),
    MAGH: ("जया एकादशी", "विजया एकादशी"),
    PHALGUN: ("आमलकी एकादशी", "पापमोचनी एकादशी"),
}
ADHIK_EKADASHI = ("पद्मिनी एकादशी", "परमा एकादशी")

S, K = 0, 15  # tithi offsets: S+3 is Shukla Chaturthi, K+3 is Krishna Chaturthi

# (name, month, zero-based tithi, window, both, neither, day offset)
RULES = [
    ("गुढीपाडवा", CHAITRA, S + 0, "sunrise", "first", "first", 0),
    ("राम नवमी", CHAITRA, S + 8, "madhyahna", "second", "first", 0),
    ("महावीर जयंती", CHAITRA, S + 12, "sunrise", "first", "first", 0),
    ("हनुमान जन्मोत्सव", CHAITRA, PURNIMA, "sunrise", "first", "first", 0),
    ("अक्षय्य तृतीया", VAISHAKH, S + 2, "sunrise3m", "second", "first", 0),
    ("बुद्धपौर्णिमा", VAISHAKH, PURNIMA, "sunrise", "first", "first", 0),
    ("वटपौर्णिमा", JYESHTHA, PURNIMA, "pradosh", "first", "first", 0),
    ("गुरुपौर्णिमा", ASHADH, PURNIMA, "sunrise3m", "first", "first", 0),
    ("नागपंचमी", SHRAVAN, S + 4, "sunrise3m", "first", "first", 0),
    ("नारळी पौर्णिमा", SHRAVAN, PURNIMA, "pradosh", "first", "first", 0),
    ("रक्षाबंधन", SHRAVAN, PURNIMA, "sunrise3m", "first", "first", 0),
    ("श्रीकृष्ण जन्माष्टमी", SHRAVAN, K + 7, "nishita", "second", "second", 0),
    ("गोपाळकाला, दहीहंडी", SHRAVAN, K + 7, "nishita", "second", "second", 1),
    ("बैलपोळा", SHRAVAN, AMAVASYA, "pradosh", "first", "first", 0),
    ("हरितालिका", BHADRAPAD, S + 2, "sunrise", "second", "first", 0),
    ("गणेश चतुर्थी", BHADRAPAD, S + 3, "madhyahna", "first", "first", 0),
    ("ऋषिपंचमी", BHADRAPAD, S + 4, "madhyahna", "first", "first", 0),
    ("अनंत चतुर्दशी", BHADRAPAD, S + 13, "sunrise", "second", "first", 0),
    ("सर्वपित्री अमावास्या", BHADRAPAD, AMAVASYA, "aparahna", "first", "first", 0),
    ("घटस्थापना, नवरात्र प्रारंभ", ASHWIN, S + 0, "sunrise", "first", "first", 0),
    ("कोजागरी पौर्णिमा", ASHWIN, PURNIMA, "nishita", "second", "first", 0),
    ("वसुबारस", ASHWIN, K + 11, "pradosh", "first", "first", 0),
    ("धनत्रयोदशी", ASHWIN, K + 12, "pradosh", "second", "first", 0),
    ("नरक चतुर्दशी", ASHWIN, K + 13, "arunodaya", "first", "first", 0),
    ("बलिप्रतिपदा, दिवाळी पाडवा", KARTIK, S + 0, "sunrise", "first", "first", 0),
    ("भाऊबीज", KARTIK, S + 1, "aparahna", "second", "second", 0),
    ("तुलसी विवाह प्रारंभ", KARTIK, S + 11, "sunrise", "first", "first", 0),
    ("त्रिपुरारी पौर्णिमा", KARTIK, PURNIMA, "pradosh", "first", "first", 0),
    ("चंपाषष्ठी", MARGASHIRSHA, S + 5, "sunrise", "first", "first", 0),
    ("श्री दत्त जयंती", MARGASHIRSHA, PURNIMA, "pradosh", "first", "first", 0),
    ("श्री गणेश जयंती", MAGH, S + 3, "madhyahna", "first", "first", 0),
    ("वसंत पंचमी", MAGH, S + 4, "madhyahna", "first", "first", 0),
    ("रथसप्तमी", MAGH, S + 6, "arunodaya", "first", "first", 0),
    ("महाशिवरात्री", MAGH, K + 13, "nishita", "second", "first", 0),
    ("होळी", PHALGUN, PURNIMA, "pradosh", "second", "first", 0),
    ("धूलिवंदन", PHALGUN, PURNIMA, "pradosh", "second", "first", 1),
    ("संत तुकाराम बीज", PHALGUN, K + 1, "sunrise", "first", "first", 0),
    ("शिवाजी महाराज जयंती, तिथीप्रमाणे", PHALGUN, K + 2, "sunrise", "first", "first", 0),
    ("रंगपंचमी", PHALGUN, K + 4, "sunrise", "first", "first", 0),
]

FIXED = {
    (1, 26): "प्रजासत्ताक दिन",
    (2, 19): "छत्रपती शिवाजी महाराज जयंती",
    (2, 27): "मराठी भाषा गौरव दिन",
    (4, 14): "डॉक्टर बाबासाहेब आंबेडकर जयंती",
    (5, 1): "महाराष्ट्र दिन",
    (8, 15): "स्वातंत्र्य दिन",
    (10, 2): "महात्मा गांधी जयंती",
    (12, 25): "नाताळ",
}


def _lakshmi_pujan(p, index):
    """Amavasya at pradosh. The later day wins if Amavasya lasts past its sunset at
    all, or covers three quarters of it with a longer Pratipada following."""
    day = p.pick(index, "pradosh", "second", "first")
    nxt = day + ONE
    end, after = p.starts[index + 1], p.starts[index + 2]
    three_prahar = p.sunrise[nxt] + 0.75 * (p.sunset[nxt] - p.sunrise[nxt])
    if end > p.sunset[nxt]:
        return nxt
    if end >= three_prahar and after - end > end - p.starts[index]:
        return nxt
    return day


def _dasara(p, index):
    """Dashami in the afternoon. The next day wins when only its afternoon has
    Shravana nakshatra (index 21) and Dashami lasts three muhurtas past its sunrise."""
    day = p.pick(index, "aparahna", "first", "first")
    nxt = day + ONE
    shravana = lambda d: 21 in map(nakshatra, p.window("aparahna", d))
    lasts = p.starts[index + 1] >= p.window("sunrise3m", nxt)[0]
    return nxt if lasts and shravana(nxt) and not shravana(day) else day


def _sankranti(p, year):
    lo, hi = ist_midnight(dt.date(year, 1, 10)), ist_midnight(dt.date(year, 1, 20))
    while hi - lo > 1e-5:
        mid = (lo + hi) / 2
        lo, hi = (lo, mid) if sidereal_sun(mid) >= 270 else (mid, hi)
    d = p.day_containing(hi)
    return d if hi <= p.sunset[d] else d + ONE


def compute(p):
    """Return (festivals: [(date, name)], ekadashis: [(smarta, bhagwat, name)])."""
    fest, ekadashis = [], []
    for j, (month, adhik) in enumerate(p.lunations):
        base = 30 * j
        if base + 32 >= len(p.starts) or not (
                p.days[3] < to_ist(p.starts[base]).date() < p.days[-36]):
            continue
        for half in (0, 1):
            name = (ADHIK_EKADASHI if adhik else EKADASHI_NAMES[month])[half]
            smarta, bhagwat = p.ekadashi(base + 15 * half + EKADASHI)
            ekadashis.append((smarta, bhagwat, name))

        chaturthi = p.pick(base + K + 3, "moonrise", "first", "second")
        fest.append((chaturthi, "अंगारकी संकष्ट चतुर्थी" if chaturthi.weekday() == 1
                     else "संकष्ट चतुर्थी"))
        if adhik:
            continue
        for name, m, tithi, window, both, neither, offset in RULES:
            if m == month:
                fest.append((p.pick(base + tithi, window, both, neither) + ONE * offset, name))
        if month == ASHWIN:
            fest.append((_dasara(p, base + S + 9), "दसरा"))
            fest.append((_lakshmi_pujan(p, base + AMAVASYA), "लक्ष्मीपूजन, दिवाळी"))
        if month == BHADRAPAD:
            d = p.day_containing(p.starts[base + 4])
            for _ in range(8):  # Jyeshtha nakshatra (index 17) at midday
                a, b = p.window("madhyahna", d)
                if nakshatra((a + b) / 2) == 17:
                    break
                d += ONE
            else:
                raise ValueError("Jyeshtha nakshatra not found")
            fest += [(d - ONE, "ज्येष्ठा गौरी आवाहन"), (d, "ज्येष्ठा गौरी पूजन"),
                     (d + ONE, "ज्येष्ठा गौरी विसर्जन")]

    for year in range(p.first.year, p.last.year + 1):
        fest += [(dt.date(year, m, d), name) for (m, d), name in FIXED.items()]
        s = _sankranti(p, year)
        fest += [(s - ONE, "भोगी"), (s, "मकर संक्रांत")]

    keep = lambda d: p.first <= d <= p.last
    return (sorted(f for f in set(fest) if keep(f[0])),
            sorted(e for e in ekadashis if keep(e[0]) or keep(e[1])))
