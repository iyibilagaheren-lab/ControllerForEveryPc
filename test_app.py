# Copyright (C) 2026 iyibilagaheren-lab

import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from main import (
    DEFAULT_PROFILE,
    LAUNCHERS,
    VK_CODES,
    detect_running_platforms,
    load_profiles,
    save_profiles,
)


class AppTests(unittest.TestCase):
    def test_default_profile_is_complete(self):
        self.assertIn("A", DEFAULT_PROFILE["buttons"])
        self.assertIn("leftStick", DEFAULT_PROFILE)

    def test_default_mappings_have_virtual_keys(self):
        for key in DEFAULT_PROFILE["buttons"].values():
            self.assertIn(key.lower(), VK_CODES)
        for key in DEFAULT_PROFILE["leftStick"].values():
            self.assertIn(key.lower(), VK_CODES)

    def test_profiles_are_loadable(self):
        profiles = load_profiles()
        self.assertGreater(len(profiles), 0)

    def test_launchers_are_detected_separately(self):
        status = detect_running_platforms({"Steam.exe", "EpicGamesLauncher.exe"})

        self.assertEqual(set(status), set(LAUNCHERS))
        self.assertTrue(status["Steam"])
        self.assertTrue(status["Epic Games"])

    def test_closed_launchers_are_reported_as_inactive(self):
        status = detect_running_platforms({"retroarch.exe"})

        self.assertFalse(status["Steam"])
        self.assertFalse(status["Epic Games"])

    def test_profiles_can_be_saved_to_a_new_user_directory(self):
        with TemporaryDirectory() as directory:
            config_path = Path(directory) / "settings" / "profiles.json"
            with patch("main.CONFIG_PATH", config_path):
                save_profiles([DEFAULT_PROFILE])
                self.assertEqual(load_profiles()[0]["name"], DEFAULT_PROFILE["name"])


if __name__ == "__main__":
    unittest.main()
