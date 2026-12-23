"""Checks against published dates. Run: python -m unittest

References: drikpanchang.com (2027) and panchangbodh.com (2026), both for New Delhi,
and the printed Marathi Kalnirnay 2027 (January to July, checked day by day).
"""
import datetime as dt
import unittest

from festivals import compute
from panchang import Panchang

EKADASHI_2026 = """01-14 01-29 02-13 02-27 03-15 03-29 04-13 04-27 05-13 05-27 06-11 06-25
07-10/07-11 07-25 08-09 08-23 09-07 09-22 10-06 10-22 11-05 11-20/11-21 12-04 12-20""".split()
EKADASHI_2027 = """01-03 01-18/01-19 02-02 02-17 03-04 03-18 04-02 04-17 05-02 05-16 06-01 06-14
06-30 07-14 07-29/07-30 08-12 08-28 09-11 09-26 10-11 10-25/10-26 11-10 11-24 12-09 12-23""".split()

FESTIVALS = {
    "गुढीपाडवा": "2024-04-09 2025-03-30 2026-03-19 2027-04-07",
    "मकर संक्रांत": "2026-01-14 2027-01-15",
    "महाशिवरात्री": "2026-02-15 2027-03-06",
    "होळी": "2027-03-21",
    "राम नवमी": "2026-03-26 2027-04-15",
    "हनुमान जन्मोत्सव": "2026-04-02 2027-04-20",
    "अक्षय्य तृतीया": "2026-04-19 2027-05-09",
    "वटपौर्णिमा": "2025-06-10 2027-06-18",
    "गुरुपौर्णिमा": "2026-07-29 2027-07-18",
    "नागपंचमी": "2025-07-29 2027-08-06",
    "रक्षाबंधन": "2025-08-09 2026-08-28 2027-08-17",
    "बैलपोळा": "2025-08-22 2027-08-31",
    "गणेश चतुर्थी": "2024-09-07 2025-08-27 2026-09-14 2027-09-04",
    "ज्येष्ठा गौरी पूजन": "2025-09-01 2027-09-08",
    "अनंत चतुर्दशी": "2025-09-06 2027-09-14",
    "घटस्थापना, नवरात्र प्रारंभ": "2025-09-22 2026-10-11 2027-09-30",
    "दसरा": "2024-10-12 2025-10-02 2026-10-20 2027-10-09 2028-09-28",
    "कोजागरी पौर्णिमा": "2025-10-06 2027-10-14",
    "धनत्रयोदशी": "2024-10-29 2025-10-18 2027-10-27",
    "नरक चतुर्दशी": "2025-10-20 2026-11-08 2027-10-28",
    "लक्ष्मीपूजन, दिवाळी": "2024-11-01 2025-10-21 2026-11-08 2027-10-29",
    "बुद्धपौर्णिमा": "2027-05-20",
    "महावीर जयंती": "2027-04-18",
    "संत तुकाराम बीज": "2027-03-24",
    "रंगपंचमी": "2027-03-27",
    "रथसप्तमी": "2027-02-13",
    "श्री गणेश जयंती": "2027-02-10",
    "भाऊबीज": "2025-10-23 2026-11-11 2027-10-31",
    "श्री दत्त जयंती": "2025-12-04 2026-12-23 2027-12-13",
}


class PanchangTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.p = Panchang(dt.date(2024, 1, 1), dt.date(2036, 12, 31))
        cls.festivals, cls.ekadashis = compute(cls.p)

    def _ekadashis(self, year):
        fmt = lambda d: d.strftime("%m-%d")
        return [fmt(s) + (f"/{fmt(b)}" if s != b else "")
                for s, b, _ in self.ekadashis if s.year == year]

    def test_ekadashi_dates_match_published(self):
        self.assertEqual(self._ekadashis(2026), EKADASHI_2026)
        self.assertEqual(self._ekadashis(2027), EKADASHI_2027)

    def test_festival_dates_match_published(self):
        for name, dates in FESTIVALS.items():
            got = {str(d) for d, n in self.festivals if n == name}
            for expected in dates.split():
                with self.subTest(festival=name, date=expected):
                    self.assertIn(expected, got)

    def test_skipped_and_repeated_tithis_match_kalnirnay(self):
        first, last = dt.date(2027, 1, 1), dt.date(2027, 7, 31)
        skipped, repeated = [], []
        for i in range((last - first).days):
            d = first + dt.timedelta(days=i)
            step = self.p.day_tithi(d + dt.timedelta(days=1)) - self.p.day_tithi(d)
            if step == 2:
                skipped.append(d.strftime("%m-%d"))
            elif step == 0:
                repeated.append(d.strftime("%m-%d"))
        self.assertEqual(skipped, "01-19 01-25 02-20 03-16 04-18 05-10 06-03 06-10 07-04 07-29".split())
        self.assertEqual(repeated, "01-10 01-31 03-03 04-25 05-27 06-18 07-22".split())

    def test_leap_months(self):
        got = [(m, self.p.day_containing(self.p.starts[30 * i]).year)
               for i, (m, adhik) in enumerate(self.p.lunations) if adhik]
        self.assertEqual(got, [(2, 2026), (0, 2029), (5, 2031), (3, 2034)])

    def test_every_yearly_festival_occurs_once_a_year(self):
        for name in FESTIVALS:
            for year in range(2024, 2037):
                n = sum(d.year == year and f == name for d, f in self.festivals)
                self.assertEqual(n, 1, (name, year))

    def test_ekadashi_gaps_are_plausible_and_split_by_one_day(self):
        days = [s for s, _, _ in self.ekadashis]
        self.assertTrue(all(12 <= (b - a).days <= 17 for a, b in zip(days, days[1:])))
        self.assertTrue(all((b - s).days in (0, 1) for s, b, _ in self.ekadashis))


if __name__ == "__main__":
    unittest.main()
