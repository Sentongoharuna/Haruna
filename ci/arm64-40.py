"""Check both ELF and zip alignment for the Fold APK, including third-party binaries."""
import struct
import sys
import zipfile

apk = sys.argv[1]
with zipfile.ZipFile(apk) as bundle, open(apk, "rb") as raw:
    modules = [entry for entry in bundle.infolist() if entry.filename.startswith("lib/") and entry.filename.endswith(".so")]
    assert modules, "Missing native libraries"
    for entry in modules:
        assert entry.filename.startswith("lib/arm64-v8a/"), entry.filename
        with bundle.open(entry) as elf:
            header = elf.read(64)
            assert header[:6] == b"\x7fELF\x02\x01" and struct.unpack_from("<H", header, 18)[0] == 183, entry.filename
            table = struct.unpack_from("<Q", header, 32)[0]
            size, count = struct.unpack_from("<HH", header, 54)
            elf.seek(table)
            segments = [elf.read(size) for _ in range(count)]
            loads = [seg for seg in segments if struct.unpack_from("<I", seg)[0] == 1]
            assert loads, entry.filename
            for segment in loads:
                alignment = struct.unpack_from("<Q", segment, 48)[0]
                offset, vaddr = struct.unpack_from("<QQ", segment, 8)
                assert alignment >= 16384 and (vaddr - offset) % 16384 == 0, entry.filename
        if entry.compress_type == zipfile.ZIP_STORED:
            raw.seek(entry.header_offset + 26)
            n, m = struct.unpack("<HH", raw.read(4))
            assert (entry.header_offset + 30 + n + m) % 16384 == 0, entry.filename
        print("16 KB", entry.filename)
    print(len(modules), "ARM64 libraries verified")
