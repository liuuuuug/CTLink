import unittest

from prepare_upload import ROOT, SUFFIXES, source_files


def bundled_names() -> set[str]:
    return {path.relative_to(ROOT).as_posix() for path in source_files()}


class PrepareUploadTest(unittest.TestCase):
    def test_shell_scripts_are_part_of_the_source_bundle(self):
        self.assertIn(".sh", SUFFIXES)
        self.assertIn(".github/scripts/run-rgp07-rgp08.sh", bundled_names())

    def test_root_documents_are_part_of_the_source_bundle(self):
        names = bundled_names()
        self.assertIn("CONTRIBUTING.md", names)
        self.assertIn("LICENSE", names)
        self.assertIn("NOTICE", names)
        self.assertIn("README.md", names)
        self.assertIn("README.zh-CN.md", names)

    def test_docs_and_tools_trees_are_bundled(self):
        names = bundled_names()
        self.assertIn("docs/README.md", names)
        self.assertIn("tools/prepare_upload.py", names)

    def test_keystore_material_is_never_bundled(self):
        names = bundled_names()
        self.assertIn("keystore.properties.example", names)
        self.assertNotIn("keystore.properties", names)
        for name in names:
            self.assertFalse(name.endswith((".jks", ".keystore")), name)


if __name__ == "__main__":
    unittest.main()
