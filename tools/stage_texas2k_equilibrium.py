"""Create separate Series 24 flat-start studies for Texas2kOneSecondDriftTest.

Run from the Plugin root with the extracted six-case directory as the argument.
Set texas2k.case.root in the drift test's JSON to testData/private/texas2k-equilibrium.
Keep the original studies for source and disturbance comparisons.
"""
import argparse
import hashlib
import json
import re
from pathlib import Path

DATA = Path(__file__).resolve().parents[1] / "ipss.test.plugin.core/testData"
CASE3 = DATA / "psse/v30/Texas2k/Texas2k_series24_case3_2024summerpeak_v30.RAW"


def wind_orders(dyr):
    # WTTQA1 already converts torque to power. Only paired REECA1 records
    # should consume that order directly (PFLAG=0). Preserve PQFLAG and gains.
    wind = set(re.findall(r"(?m)^\s*(\d+)\s+'WTTQA1'\s+(\S+)", dyr))
    changed = []

    def power_order(match):
        if match.groups() not in wind:
            return match[0]
        changed.append("/".join(match.groups()))
        return match[0][:-1] + "0"

    pattern = r"(?m)^\s*(\d+)\s+'REECA1'\s+(\S+)(?:\s+\S+){4}\s+1(?=\s)"
    return re.sub(pattern, power_order, dyr), changed


def governor_range(record, mbase):
    # Series 24 has one record per line and zero stator resistance.
    # At unit head HYGOV uses P = At * (gate - Qnl) on machine base.
    if record[1] == "'HYGOV'":
        gain, offset = float(record[12]) * mbase, float(record[14])
        limits = (10, 9)
    else:
        # GGOV1 uses P = Kturb * (valve - Wfnl) on turbine base.
        gain = float(record[16]) * (float(record[32]) or mbase)
        offset, limits = float(record[17]), (14, 13)
    return tuple(gain * (float(record[i]) - offset) for i in limits)


def redispatch(raw, dyr, netted):
    governors = {}
    for line in dyr.splitlines():
        fields = line.split()
        if len(fields) > 2 and fields[1] in ("'HYGOV'", "'GGOV1'"):
            governors[fields[0], fields[2]] = fields
    lines = raw.splitlines(keepends=True)
    end_bus = next(i for i, line in enumerate(lines) if 'END OF BUS DATA' in line)
    swing = {row[0].strip() for line in lines[3:end_bus]
             if len(row := line.split(',')) >= 4 and row[3].strip() == '3'}
    start = next(i for i, line in enumerate(lines) if 'BEGIN GENERATOR DATA' in line)
    end = next(i for i, line in enumerate(lines) if 'END OF GENERATOR DATA' in line)
    changes, free = {}, []
    for i in range(start + 1, end):
        row = lines[i].split(',')
        bus, unit = row[0].strip(), row[1].strip("' ")
        governor = governors.get((bus, unit))
        if not governor or bus in swing or bus in netted or int(row[14]) == 0:
            continue
        p = float(row[2])
        lo, hi = governor_range(governor, float(row[8]))
        lo, hi = max(lo, float(row[17])), min(hi, float(row[16]))
        if lo > hi or float(row[9]) != 0:
            raise ValueError(f"Check generator limits or stator resistance at {bus}/{unit}")
        if p < lo - 1e-6 or p > hi + 1e-6:
            changes[i] = max(lo, min(p, hi)) - p
        elif lo < p < hi:
            free.append((i, p - lo, hi - p))

    # Share the offset by remaining capability, so the swing only covers
    # changes in losses. Never widen a governor or generator limit.
    delta = sum(changes.values())
    constrained = set(changes)
    if delta:
        room = {i: down if delta > 0 else up for i, down, up in free}
        total = sum(room.values())
        if total < abs(delta):
            raise ValueError("Insufficient redispatch capability")
        changes.update({i: -delta * available / total for i, available in room.items()})

    audit = []
    for i, adjustment in changes.items():
        row = lines[i].split(',')
        p = float(row[2])
        row[2] = f"{p + adjustment:.9f}"
        lines[i] = ','.join(row)
        audit.append(dict(bus=int(row[0]), unit=row[1].strip("' "), before_mw=p,
                          after_mw=float(row[2]), constrained=i in constrained))
    return ''.join(lines), audit


def stage(source, destination):
    destination.mkdir(parents=True, exist_ok=False)
    manifest = {}
    for n in range(1, 7):
        directory, = source.glob(f"Texas2k_series24_case{n}_*")
        raw = CASE3 if n == 3 else directory / (directory.name + '.RAW')
        if n == 1:
            raw = directory / 'Texas2k_series24_case1_2016summerPeak.RAW'
        dyr = directory / f"dynamic_models_case{n}.dyr"
        gnet = directory / f"dynamic_models_case{n}_gnet.idv"
        remove = directory / f"dynamic_models_case{n}_MODREMOVE.idv"
        target = destination / directory.name
        target.mkdir()
        text = dyr.read_bytes().decode('latin1')
        wind, pairs = wind_orders(text)
        network, moves = redispatch(raw.read_bytes().decode('latin1'), text,
                                    set(gnet.read_text().split()))
        hashes = {}
        for path, data in [(raw, network.encode('latin1')), (dyr, wind.encode('latin1')),
                           (gnet, gnet.read_bytes()), (remove, remove.read_bytes())]:
            (target / path.name).write_bytes(data)
            hashes[path.name] = dict(source=hashlib.sha256(path.read_bytes()).hexdigest(),
                                     prepared=hashlib.sha256(data).hexdigest())
        manifest[directory.name] = dict(sha256=hashes, wind_pflag_zero=pairs, dispatch=moves)
    (destination / 'changes.json').write_text(json.dumps(manifest, indent=2) + '\n')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('--destination', type=Path, default=DATA / 'private/texas2k-equilibrium')
    args = parser.parse_args()
    stage(args.source, args.destination)
