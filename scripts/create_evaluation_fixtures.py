"""Create reproducible synthetic DOCX fixtures without third-party packages."""

import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parents[1]
TEMPLATE = ROOT / "docs/demo/studymate-demo-unit-testing.docx"
W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
ET.register_namespace("w", W)

DOCUMENTS = {
    "software-testing.docx": [
        "A unit test checks one isolated function or class.",
        "Arrange prepares the input data before execution.",
        "Act calls the behavior being tested.",
        "Assert compares actual and expected results.",
        "A mock replaces an external dependency such as a repository.",
        "Unit tests should run quickly and produce repeatable results.",
        "An integration test checks cooperation between components.",
        "An end-to-end test exercises a complete user journey.",
        "A regression test catches behavior that breaks after a change.",
        "Test isolation prevents one test from altering another test.",
    ],
    "relational-databases.docx": [
        "A primary key uniquely identifies a row in a table.",
        "A foreign key references a key in another table.",
        "A SQL JOIN combines rows using a relationship condition.",
        "An index can speed up searches on selected columns.",
        "A database transaction groups operations into one unit.",
        "ROLLBACK reverses the changes made by a transaction.",
        "A unique constraint prevents duplicate values in a column.",
        "Normalization reduces duplicated data across tables.",
        "A repository reads and writes persisted records.",
        "A migration changes the database schema in a controlled way.",
    ],
    "computer-networks.docx": [
        "IP addresses and routes packets between networks.",
        "TCP provides reliable delivery in the correct order.",
        "UDP sends datagrams without guaranteeing delivery.",
        "DNS translates a domain name into an IP address.",
        "HTTP is an application protocol for web requests.",
        "HTTPS protects HTTP traffic with TLS encryption.",
        "A router forwards packets toward another network.",
        "Latency is the delay before a response arrives.",
        "Bandwidth describes how much data can be transferred per second.",
        "A firewall filters network traffic according to rules.",
    ],
}


def document_xml(lines):
    root = ET.Element(f"{{{W}}}document")
    body = ET.SubElement(root, f"{{{W}}}body")
    for line in lines:
        paragraph = ET.SubElement(body, f"{{{W}}}p")
        run = ET.SubElement(paragraph, f"{{{W}}}r")
        ET.SubElement(run, f"{{{W}}}t").text = line
    return ET.tostring(root, encoding="utf-8", xml_declaration=True)


def main(output_dir):
    output_dir.mkdir(parents=True, exist_ok=True)
    with ZipFile(TEMPLATE) as source:
        for name, lines in DOCUMENTS.items():
            with ZipFile(output_dir / name, "w") as target:
                for member in source.infolist():
                    content = document_xml(lines) if member.filename == "word/document.xml" else source.read(member.filename)
                    target.writestr(member.filename, content, compress_type=member.compress_type)
            print(output_dir / name)


if __name__ == "__main__":
    main(Path(sys.argv[1]))
