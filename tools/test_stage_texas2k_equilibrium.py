import unittest

from stage_texas2k_equilibrium import governor_range, redispatch, wind_orders


class Texas2kPreparationTest(unittest.TestCase):
    def test_wind_pair_uses_both_bus_and_unit_and_preserves_other_flags(self):
        wind = "5 'WTTQA1' 1 1 /\r\n"
        row = "5 'REECA1' 1 0 0 1 1 1 1 0.85 /\r\n"
        other = row.replace("1' 1 ", "1' 2 ") + row.replace("5 '", "6 '")
        text, changed = wind_orders(wind + row + other)
        self.assertEqual(["5/1"], changed)
        self.assertEqual(wind + "5 'REECA1' 1 0 0 1 1 0 1 0.85 /\r\n" + other, text)
        self.assertEqual((text, []), wind_orders(text))

    def test_turbine_base_determines_minimum_dispatch(self):
        record = "1 'GGOV1' 1".split() + ['0'] * 30
        record[13:18] = ['1', '.15', '.3', '1.09', '.08']
        record[32] = '510.125'
        lower, _ = governor_range(record, 556.5)
        self.assertAlmostEqual(38.9225375, lower)

    def test_hydro_limits_and_proportional_redispatch(self):
        # Unit 1 is 3 MW above its limit. Units 2 and 3 have 10 and 20 MW spare.
        # Unit 4 is the swing, 5 is netted and 6 is offline.
        raw = "header\nlabel\ncomment\n4,'REF',100,3\n0 / END OF BUS DATA, BEGIN GENERATOR DATA\n"
        dyr = ""
        for bus, mw in enumerate([93, 80, 70, 0, 0, 0], 1):
            raw += f"{bus},'1 ',{mw},0,0,0,1,0,100,0,0,0,0,1,{int(bus != 6)},100,100,0\n"
            dyr += f"{bus} 'HYGOV' 1 .05 .66 9.79 .17 .43 .18 1 0 1.1 1 .2 .1 /\n"
        raw += "0 / END OF GENERATOR DATA\n"
        prepared, changes = redispatch(raw, dyr, {'5'})
        self.assertEqual({1: 90, 2: 81, 3: 72}, {c['bus']: c['after_mw'] for c in changes})
        self.assertEqual((prepared, []), redispatch(prepared, dyr, {'5'}))
        with self.assertRaisesRegex(ValueError, 'Insufficient'):
            redispatch(raw, dyr, {'2', '3', '5'})
