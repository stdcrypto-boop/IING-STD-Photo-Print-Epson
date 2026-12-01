"""Exercise the production ESC/P-R encoder and inspect the generated job framing."""
import os
from pathlib import Path
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]


def check_job(data):
    assert data.startswith(b"\0\0\0\x1b\x01@EJL 1284.4\n")
    mode = b"\x1b(R\x06\x00\x00ESCPR"
    start = b"\x1bp\x00\x00\x00\x00sttp"
    end = b"\x1bp\x01\x00\x00\x00endp"
    name = b"\x1bp\x01\x00\x00\x00setn"
    trailer = b"\x1bj\x00\x00\x00\x00endj"
    assert mode in data and data.count(start) == 2
    cursor = data.index(start)
    for remaining in (2, 1):
        assert data[cursor:cursor + len(start)] == start
        cursor += len(start)
        assert data[cursor:cursor + len(name) + 1] == name + bytes([remaining])
        cursor += len(name) + 1
        for row in range(24, 48):
            assert data[cursor:cursor + 2] == b"\x1bd"
            assert data[cursor + 6:cursor + 10] == b"dsnd"
            length = int.from_bytes(data[cursor + 2:cursor + 6], "little")
            assert length > 7
            assert int.from_bytes(data[cursor + 10:cursor + 14], "big") == row
            cursor += 10 + length
        assert data[cursor:cursor + len(end) + 1] == end + bytes([remaining - 1])
        cursor += len(end) + 1
    assert data[cursor:cursor + len(trailer)] == trailer
    assert data.endswith(b"JE\x01\x00\x00\x1b\x00\x00\x00")


with tempfile.TemporaryDirectory(prefix="escpr-test-") as workspace:
    destination = Path(workspace)
    source = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else destination / "upstream"
    if len(sys.argv) == 1:
        subprocess.run(["bash", ROOT / "tools/prepare-escpr.sh", source], check=True)
    flags = ["-fsanitize=address,undefined", "-fno-sanitize-recover=all", "-no-pie"] \
        if os.environ.get("ESCPR_SANITIZE") == "1" else []
    executable = destination / "test-escpr"
    subprocess.run(["bash", ROOT / "tools/build-escpr.sh", source, "cc", executable,
                    ROOT / "tools/test-escpr.c", *flags], check=True)
    subprocess.run([executable, destination], check=True)
    jobs = list(destination.glob("*.prn"))
    assert len(jobs) == 10
    for job in jobs:
        check_job(job.read_bytes())
    print("ESC/P-R: 10 jobs, 20 pages, raster frames, page counts and job endings verified")
