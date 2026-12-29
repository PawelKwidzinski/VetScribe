#!/usr/bin/env python3
"""Generate lexicon YAML resources from the prepared terminology asset."""

from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSET = ROOT / "assets" / "Baza Terminologii Weterynaryjnej dla ASR.txt"
OUTPUT = ROOT / "src" / "main" / "resources" / "lexicons"
lines = ASSET.read_text(encoding="utf-8").splitlines()
OUTPUT.mkdir(parents=True, exist_ok=True)


def quote(value):
    return '"' + value.replace("\\", "\\\\").replace('"', '\\"') + '"'


def write_lines(name, content):
    (OUTPUT / name).write_text("\n".join(content).rstrip() + "\n", encoding="utf-8")


def section(start_marker, end_marker):
    start = next(i for i, line in enumerate(lines) if line.strip().startswith(start_marker))
    end = next((i for i in range(start + 1, len(lines)) if lines[i].strip().startswith(end_marker)), len(lines))
    return start, end


# The physical-examination YAML block is copied verbatim from the asset.
start = next(i for i, line in enumerate(lines) if line.strip() == "physicalExaminationDictionary:")
end = next(i for i in range(start + 1, len(lines)) if lines[i].startswith("SEKCJA 3:"))
write_lines("parameter-synonyms.yml", lines[start:end])

# Section 5 is the authoritative Whisper initial_prompt term list.
start, _ = section("SEKCJA 5:", "Uwaga architektoniczna")
prompt_line = next(line for line in lines[start:] if line.startswith("skala Levine'a"))
terms = [term.strip() for term in prompt_line.split(",")]
write_lines("whisper-prompts.yml", ["terms:"] + [f"  - {quote(term)}" for term in terms])

# Section 1 contains five-line canonical / spoken / typo / verification records.
start, end = section("SEKCJA 1:", "SEKCJA 2:")
corrections = []
current = []
headers = {"activeSubstance", "spokenVariants", "likelyWhisperTypos", "Weryfikacja PL"}
for line in lines[start:end]:
    if not line.startswith("\t"):
        current = []
        continue
    value = line.lstrip("\t")
    if value in headers:
        continue
    current.append(value)
    if len(current) == 5:
        corrections.append(
            {
                "canonical": current[0],
                "spokenVariants": current[2],
                "likelyWhisperTypos": current[3],
            }
        )
        current = []
correction_lines = ["corrections:"]
for correction in corrections:
    correction_lines.append(f"  - canonical: {quote(correction['canonical'])}")
    correction_lines.append(f"    spokenVariants: {quote(correction['spokenVariants'])}")
    correction_lines.append(f"    likelyWhisperTypos: {quote(correction['likelyWhisperTypos'])}")
write_lines("asr-corrections.yml", correction_lines)

# Section 3 contains four-tab-field owner symptom records.
start, end = section("SEKCJA 3:", "SEKCJA 4:")
label = next(i for i in range(start, end) if lines[i] == "label")
i = label + 4
symptoms = []
while i + 3 < end:
    if not lines[i].strip():
        i += 1
        continue
    symptoms.append(
        {
            "label": lines[i].lstrip("\t"),
            "specialtyTag": lines[i + 1].lstrip("\t"),
            "ownerPhrases": lines[i + 2].lstrip("\t"),
            "antiFalsePositiveNote": lines[i + 3].lstrip("\t"),
        }
    )
    i += 4
symptom_lines = ["symptoms:"]
for symptom in symptoms:
    symptom_lines.append(f"  - label: {quote(symptom['label'])}")
    symptom_lines.append(f"    specialtyTag: {quote(symptom['specialtyTag'])}")
    symptom_lines.append(f"    ownerPhrases: {quote(symptom['ownerPhrases'])}")
    symptom_lines.append(f"    antiFalsePositiveNote: {quote(symptom['antiFalsePositiveNote'])}")
write_lines("symptom-lexicon.yml", symptom_lines)

# Section 4 contains diagnosis/name/spoken-variant/note records.
start, end = section("SEKCJA 4:", "SEKCJA 5:")
header = next(i for i in range(start, end) if lines[i] == "Oficjalna polska nazwa choroby")
i = header + 4
diagnoses = []
while i + 3 < end:
    if not lines[i].strip():
        i += 1
        continue
    diagnoses.append(
        {
            "officialPolishName": lines[i].lstrip("\t"),
            "veNomName": lines[i + 1].lstrip("\t"),
            "spokenVariants": lines[i + 2].lstrip("\t"),
            "notes": lines[i + 3].lstrip("\t"),
        }
    )
    i += 4
diagnosis_lines = ["diagnosisSynonyms:"]
for diagnosis in diagnoses:
    diagnosis_lines.append(f"  - officialPolishName: {quote(diagnosis['officialPolishName'])}")
    diagnosis_lines.append(f"    veNomName: {quote(diagnosis['veNomName'])}")
    diagnosis_lines.append(f"    spokenVariants: {quote(diagnosis['spokenVariants'])}")
    diagnosis_lines.append(f"    notes: {quote(diagnosis['notes'])}")
write_lines("srw-synonyms.yml", diagnosis_lines)

# Numeric values are explicitly review bands, not diagnostic thresholds.
# Other uses wider conservative bands for rabbits/exotics as required by US-012/US-013.
species_ranges = """# Fail-Safe review bands; not diagnostic thresholds.
species:
  Dog:
    rectalTempC: {min: 37.5, max: 39.5}
    heartRateBpm: {min: 60, max: 180}
    respirationRatePerMin: {min: 10, max: 40}
    systolicBpMmHg: {min: 90, max: 180}
    painScore: {min: 0, max: 10}
    bcs: {min: 1, max: 9}
    mcs: {min: 1, max: 9}
  Cat:
    rectalTempC: {min: 38.0, max: 39.5}
    heartRateBpm: {min: 140, max: 220}
    respirationRatePerMin: {min: 20, max: 40}
    systolicBpMmHg: {min: 90, max: 180}
    painScore: {min: 0, max: 10}
    bcs: {min: 1, max: 9}
    mcs: {min: 1, max: 9}
  Other:
    wideConservative: true
    reviewBand: wide
    rectalTempC: {min: 36.0, max: 41.0}
    heartRateBpm: {min: 40, max: 240}
    respirationRatePerMin: {min: 5, max: 60}
    systolicBpMmHg: {min: 70, max: 220}
    painScore: {min: 0, max: 10}
    bcs: {min: 1, max: 9}
    mcs: {min: 1, max: 9}
"""
(OUTPUT / "species-ranges.yml").write_text(species_ranges, encoding="utf-8")

print(f"Generated {len(terms)} Whisper terms, {len(corrections)} corrections, "
      f"{len(symptoms)} symptoms and {len(diagnoses)} diagnosis synonyms")
