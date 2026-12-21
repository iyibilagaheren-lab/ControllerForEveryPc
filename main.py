# Copyright (C) 2026 iyibilagaheren-lab

import json
import os
import sys
import tkinter as tk
from ctypes import Structure, c_ushort, c_short, c_ubyte, c_uint, byref, sizeof, windll
from pathlib import Path

import psutil


APP_NAME = "JOY Controller"
RESOURCE_DIR = Path(getattr(sys, "_MEIPASS", Path(__file__).parent))
if getattr(sys, "frozen", False):
    CONFIG_PATH = Path(os.environ.get("APPDATA", Path.home())) / APP_NAME / "profiles.json"
else:
    CONFIG_PATH = Path(__file__).with_name("profiles.json")

XINPUT_GAMEPAD_DPAD_UP = 0x0001
XINPUT_GAMEPAD_DPAD_DOWN = 0x0002
XINPUT_GAMEPAD_DPAD_LEFT = 0x0004
XINPUT_GAMEPAD_DPAD_RIGHT = 0x0008
XINPUT_GAMEPAD_A = 0x1000
XINPUT_GAMEPAD_B = 0x2000
XINPUT_GAMEPAD_X = 0x4000
XINPUT_GAMEPAD_Y = 0x8000
XINPUT_GAMEPAD_LEFT_SHOULDER = 0x0100
XINPUT_GAMEPAD_RIGHT_SHOULDER = 0x0200
XINPUT_GAMEPAD_START = 0x0010
XINPUT_GAMEPAD_BACK = 0x0020

EMULATOR_PROCESSES = {
    "RetroArch": ("retroarch.exe",),
    "Dolphin": ("dolphin.exe",),
    "PCSX2": ("pcsx2-qt.exe", "pcsx2.exe"),
    "RPCS3": ("rpcs3.exe",),
    "Cemu": ("cemu.exe",),
    "Yuzu / Lemonade": ("yuzu.exe", "suyu.exe", "lemonade.exe"),
}

LAUNCHERS = {
    "Steam": {"processes": ("steam.exe",), "accent": "#8bb8ff", "initials": "S"},
    "Epic Games": {
        "processes": ("epicgameslauncher.exe",),
        "accent": "#f4f4f5",
        "initials": "E",
    },
}

DEFAULT_PROFILE = {
    "name": "Varsayilan",
    "deadzone": 12000,
    "buttons": {
        "A": "z",
        "B": "x",
        "X": "a",
        "Y": "s",
        "LB": "q",
        "RB": "e",
        "Start": "enter",
        "Back": "escape",
        "DPadUp": "up",
        "DPadDown": "down",
        "DPadLeft": "left",
        "DPadRight": "right",
    },
    "leftStick": {
        "up": "w",
        "down": "s",
        "left": "a",
        "right": "d",
    },
}


class XInputGamepad(Structure):
    _fields_ = [
        ("wButtons", c_ushort),
        ("bLeftTrigger", c_ubyte),
        ("bRightTrigger", c_ubyte),
        ("sThumbLX", c_short),
        ("sThumbLY", c_short),
        ("sThumbRX", c_short),
        ("sThumbRY", c_short),
    ]


class XInputState(Structure):
    _fields_ = [("dwPacketNumber", c_uint), ("Gamepad", XInputGamepad)]


class KeyBdInput(Structure):
    _fields_ = [
        ("wVk", c_ushort),
        ("wScan", c_ushort),
        ("dwFlags", c_uint),
        ("time", c_uint),
        ("dwExtraInfo", c_uint),
    ]


class InputUnion(Structure):
    _fields_ = [("ki", KeyBdInput)]


class InputStructure(Structure):
    _fields_ = [("type", c_uint), ("union", InputUnion)]


VK_CODES = {
    "enter": 0x0D,
    "escape": 0x1B,
    "left": 0x25,
    "up": 0x26,
    "right": 0x27,
    "down": 0x28,
    "a": 0x41,
    "d": 0x44,
    "e": 0x45,
    "q": 0x51,
    "s": 0x53,
    "w": 0x57,
    "x": 0x58,
    "z": 0x5A,
}


def load_profiles():
    for path in (CONFIG_PATH, RESOURCE_DIR / "profiles.json"):
        if path.exists():
            with path.open("r", encoding="utf-8") as file:
                data = json.load(file)
            return data.get("profiles", [DEFAULT_PROFILE])
    return [DEFAULT_PROFILE]


def save_profiles(profiles):
    CONFIG_PATH.parent.mkdir(parents=True, exist_ok=True)
    with CONFIG_PATH.open("w", encoding="utf-8") as file:
        json.dump({"profiles": profiles}, file, ensure_ascii=False, indent=2)


def send_key(key, down):
    vk = VK_CODES.get(str(key).lower())
    if vk is None:
        return
    event = InputStructure()
    event.type = 1
    event.union.ki = KeyBdInput(vk, 0, 0 if down else 0x0002, 0, 0)
    windll.user32.SendInput(1, byref(event), sizeof(event))


def controller_packet(index):
    if not hasattr(controller_packet, "xinput"):
        for library in ("xinput1_4.dll", "xinput1_3.dll", "xinput9_1_0.dll"):
            try:
                controller_packet.xinput = windll.LoadLibrary(library)
                break
            except OSError:
                continue
        else:
            controller_packet.xinput = None
    if controller_packet.xinput is None:
        return None
    state = XInputState()
    result = controller_packet.xinput.XInputGetState(index, byref(state))
    return state.Gamepad if result == 0 else None


def running_emulator():
    names = {
        (process.info["name"] or "").lower()
        for process in psutil.process_iter(["name"])
    }
    for emulator, executables in EMULATOR_PROCESSES.items():
        if names.intersection(executables):
            return emulator
    return None


def detect_running_platforms(process_names):
    names = {name.lower() for name in process_names if name}
    return {
        launcher: any(process in names for process in info["processes"])
        for launcher, info in LAUNCHERS.items()
    }


class App(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("JOY | Oyun Kolu Merkezi")
        self.geometry("1080x700")
        self.minsize(900, 620)
        self.configure(bg="#0b1020")
        self.running = True
        self.pressed_keys = set()
        self.profiles = load_profiles()
        self.profile = self.profiles[0]
        self.page = "overview"
        self.launcher_status = {}
        self.platform_status_labels = {}

        self._build_sidebar()
        self.content = tk.Frame(self, bg="#0f1729")
        self.content.pack(side="left", fill="both", expand=True)
        self._build_header()
        self.page_body = tk.Frame(self.content, bg="#0f1729")
        self.page_body.pack(fill="both", expand=True, padx=32, pady=(18, 28))

        self.protocol("WM_DELETE_WINDOW", self.stop)
        self.show_page("overview")
        self.poll_controller()
        self.poll_emulators()

    def _build_sidebar(self):
        sidebar = tk.Frame(self, bg="#0b1020", width=220)
        sidebar.pack(side="left", fill="y")
        sidebar.pack_propagate(False)

        brand = tk.Frame(sidebar, bg="#0b1020")
        brand.pack(fill="x", padx=22, pady=(27, 38))
        tk.Label(
            brand, text="JOY", bg="#0b1020", fg="#8b9cff",
            font=("Segoe UI", 22, "bold"),
        ).pack(anchor="w")
        tk.Label(
            brand, text="CONTROLLER HUB", bg="#0b1020", fg="#68738d",
            font=("Segoe UI", 8, "bold"),
        ).pack(anchor="w", pady=(1, 0))

        tk.Label(
            sidebar, text="MENÜ", bg="#0b1020", fg="#56617a",
            font=("Segoe UI", 8, "bold"),
        ).pack(anchor="w", padx=24, pady=(0, 9))
        self.nav_buttons = {}
        for key, label in (
            ("overview", "Genel bakış"),
            ("launchers", "Oyun platformları"),
            ("profiles", "Kontrol profili"),
        ):
            button = tk.Button(
                sidebar,
                text=f"   {label}",
                command=lambda page=key: self.show_page(page),
                anchor="w",
                relief="flat",
                bd=0,
                padx=10,
                pady=11,
                font=("Segoe UI", 10, "bold"),
                cursor="hand2",
                bg="#0b1020",
                fg="#9aa5bd",
                activebackground="#1b2540",
                activeforeground="#ffffff",
            )
            button.pack(fill="x", padx=12, pady=2)
            self.nav_buttons[key] = button

        footer = tk.Frame(sidebar, bg="#111a2e", padx=12, pady=12)
        footer.pack(side="bottom", fill="x", padx=13, pady=16)
        tk.Label(
            footer, text="XINPUT DURUMU", bg="#111a2e", fg="#6f7c98",
            font=("Segoe UI", 8, "bold"),
        ).pack(anchor="w")
        self.sidebar_controller = tk.Label(
            footer, text="Kol bekleniyor", bg="#111a2e", fg="#c1cadb",
            font=("Segoe UI", 9),
        )
        self.sidebar_controller.pack(anchor="w", pady=(5, 0))

    def _build_header(self):
        header = tk.Frame(self.content, bg="#0f1729")
        header.pack(fill="x", padx=32, pady=(25, 4))
        tk.Label(
            header, text="OYUN KOLU YARDIMCISI", bg="#0f1729", fg="#7986a5",
            font=("Segoe UI", 8, "bold"),
        ).pack(anchor="w")
        self.heading = tk.Label(
            header, text="", bg="#0f1729", fg="#f2f5fb",
            font=("Segoe UI", 22, "bold"),
        )
        self.heading.pack(anchor="w", pady=(4, 0))
        self.subheading = tk.Label(
            header, text="", bg="#0f1729", fg="#8995ad",
            font=("Segoe UI", 10),
        )
        self.subheading.pack(anchor="w", pady=(3, 0))

    def _clear_page(self):
        for child in self.page_body.winfo_children():
            child.destroy()

    def _card(self, parent, title, accent="#8b9cff"):
        card = tk.Frame(parent, bg="#172137", padx=18, pady=16)
        tk.Label(
            card, text=title.upper(), bg="#172137", fg=accent,
            font=("Segoe UI", 8, "bold"),
        ).pack(anchor="w")
        return card

    def _platform_card(self, parent, name, subtitle, initials, accent, status):
        card = tk.Frame(parent, bg="#172137", padx=16, pady=14)
        card.grid_propagate(False)
        card.configure(height=145)
        card.grid_columnconfigure(1, weight=1)

        badge = tk.Label(
            card, text=initials, width=3, height=1, bg="#26324c", fg=accent,
            font=("Segoe UI", 16, "bold"),
        )
        badge.grid(row=0, column=0, rowspan=2, sticky="nw", padx=(0, 12))
        tk.Label(
            card, text=name, bg="#172137", fg="#eef2fa",
            font=("Segoe UI", 12, "bold"),
        ).grid(row=0, column=1, sticky="w")
        tk.Label(
            card, text=subtitle, bg="#172137", fg="#8491aa",
            font=("Segoe UI", 9),
        ).grid(row=1, column=1, sticky="w", pady=(3, 0))

        status_color = "#54d69a" if status else "#8491aa"
        status_text = "AÇIK" if status else "BEKLENİYOR"
        status_label = tk.Label(
            card, text=f"●  {status_text}", bg="#172137", fg=status_color,
            font=("Segoe UI", 8, "bold"),
        )
        status_label.grid(row=2, column=0, columnspan=2, sticky="w", pady=(20, 0))
        self.platform_status_labels[name] = status_label
        return card

    def show_page(self, page):
        self.page = page
        self._clear_page()
        self.platform_status_labels = {}
        for key, button in self.nav_buttons.items():
            selected = key == page
            button.configure(
                bg="#1b2540" if selected else "#0b1020",
                fg="#ffffff" if selected else "#9aa5bd",
            )

        if page == "launchers":
            self.heading.configure(text="Oyun platformları")
            self.subheading.configure(text="Steam, Epic Games ve emülatör durumlarını ayrı ayrı takip et.")
            self._show_launchers()
        elif page == "profiles":
            self.heading.configure(text="Kontrol profili")
            self.subheading.configure(text="Aktif tuş eşlemesini ve oyun kolu profilini görüntüle.")
            self._show_profile()
        else:
            self.heading.configure(text="Genel bakış")
            self.subheading.configure(text="Oyun kolu ve oyun platformlarının durumu tek yerde.")
            self._show_overview()

    def _show_launchers(self):
        tk.Label(
            self.page_body, text="PC LAUNCHER'LARI", bg="#0f1729", fg="#8995ad",
            font=("Segoe UI", 9, "bold"),
        ).pack(anchor="w", pady=(4, 10))
        grid = tk.Frame(self.page_body, bg="#0f1729")
        grid.pack(fill="x")
        for column, (name, info) in enumerate(LAUNCHERS.items()):
            card = self._platform_card(
                grid, name, "Masaüstü oyun mağazası", info["initials"],
                info["accent"], self.launcher_status.get(name, False),
            )
            card.grid(row=0, column=column, sticky="nsew", padx=(0 if column == 0 else 10, 0), pady=4)
            grid.grid_columnconfigure(column, weight=1, uniform="launchers")

        tk.Label(
            self.page_body, text="EMÜLATÖRLER", bg="#0f1729", fg="#8995ad",
            font=("Segoe UI", 9, "bold"),
        ).pack(anchor="w", pady=(26, 10))
        emulator = self._card(self.page_body, "Algılama", "#c5a5ff")
        emulator.pack(fill="x")
        self.emulator_status = tk.Label(
            emulator, text="Henüz bir emülatör algılanmadı",
            bg="#172137", fg="#d7deec", font=("Segoe UI", 11),
        )
        self.emulator_status.pack(anchor="w", pady=(12, 0))
        tk.Label(
            emulator, text="RetroArch · Dolphin · PCSX2 · RPCS3 · Cemu · Yuzu / Lemonade",
            bg="#172137", fg="#8491aa", font=("Segoe UI", 9),
        ).pack(anchor="w", pady=(7, 0))

    def _show_overview(self):
        status_row = tk.Frame(self.page_body, bg="#0f1729")
        status_row.pack(fill="x", pady=(0, 20))
        self.status = tk.Label(
            status_row, text="●  Oyun kolu aranıyor", bg="#172137", fg="#c1cadb",
            padx=14, pady=10, font=("Segoe UI", 9, "bold"),
        )
        self.status.pack(side="left")
        tk.Label(
            status_row, text="XInput üzerinden bağlantı", bg="#0f1729", fg="#7986a5",
            font=("Segoe UI", 9),
        ).pack(side="right", pady=9)

        tk.Label(
            self.page_body, text="PLATFORM DURUMU", bg="#0f1729", fg="#8995ad",
            font=("Segoe UI", 9, "bold"),
        ).pack(anchor="w", pady=(0, 10))
        grid = tk.Frame(self.page_body, bg="#0f1729")
        grid.pack(fill="x")
        for column, (name, info) in enumerate(LAUNCHERS.items()):
            card = self._platform_card(
                grid, name, "PC oyun mağazası", info["initials"], info["accent"],
                self.launcher_status.get(name, False),
            )
            card.grid(row=0, column=column, sticky="nsew", padx=(0 if column == 0 else 10, 0))
            grid.grid_columnconfigure(column, weight=1, uniform="overview")
        emulator_card = self._platform_card(
            grid, "Emülatörler", "Retro oyun platformları", "RET", "#c5a5ff",
            bool(getattr(self, "current_emulator", None)),
        )
        emulator_card.grid(row=0, column=2, sticky="nsew", padx=(10, 0))
        grid.grid_columnconfigure(2, weight=1, uniform="overview")

        profile_card = self._card(self.page_body, "Aktif tuş eşlemesi")
        profile_card.pack(fill="x", pady=(22, 0))
        self._profile_contents(profile_card)

    def _show_profile(self):
        profile_card = self._card(self.page_body, "Profil seçimi")
        profile_card.pack(fill="x", pady=(4, 14))
        tk.Label(
            profile_card, text="Kullanılan profil", bg="#172137", fg="#8995ad",
            font=("Segoe UI", 9),
        ).pack(anchor="w", pady=(14, 5))
        self.profile_var = tk.StringVar(value=self.profile["name"])
        menu = tk.OptionMenu(
            profile_card, self.profile_var, *[item["name"] for item in self.profiles],
            command=self.change_profile,
        )
        menu.configure(
            bg="#26324c", fg="#f2f5fb", activebackground="#354363",
            activeforeground="#ffffff", relief="flat", borderwidth=0,
            highlightthickness=0, font=("Segoe UI", 10), padx=10, pady=5,
        )
        menu["menu"].configure(bg="#26324c", fg="#f2f5fb", activebackground="#354363")
        menu.pack(anchor="w")
        mapping_card = self._card(self.page_body, "Tuş eşlemesi")
        mapping_card.pack(fill="x")
        self._profile_contents(mapping_card)

    def _profile_contents(self, card):
        mapping = (
            ("SOL ÇUBUK", "W  A  S  D"),
            ("A  /  B  /  X  /  Y", "Z  /  X  /  A  /  S"),
            ("LB  /  RB", "Q  /  E"),
            ("D-PAD", "Ok tuşları"),
            ("START  /  BACK", "Enter  /  Escape"),
        )
        for label, keys in mapping:
            row = tk.Frame(card, bg="#172137")
            row.pack(fill="x", pady=5)
            tk.Label(
                row, text=label, bg="#172137", fg="#8995ad",
                font=("Segoe UI", 9, "bold"),
            ).pack(side="left")
            tk.Label(
                row, text=keys, bg="#172137", fg="#e6ebf5",
                font=("Segoe UI", 9),
            ).pack(side="right")

    def _update_launcher_cards(self):
        for name, label in self.platform_status_labels.items():
            active = (
                self.current_emulator is not None
                if name == "Emülatörler"
                else self.launcher_status.get(name, False)
            )
            label.configure(
                text=f"●  {'AÇIK' if active else 'BEKLENİYOR'}",
                fg="#54d69a" if active else "#8491aa",
            )

    def change_profile(self, name):
        self.profile = next(profile for profile in self.profiles if profile["name"] == name)
        if hasattr(self, "status") and self.status.winfo_exists():
            self.status.configure(text=f"●  Profil seçildi: {name}")

    def set_key_state(self, key, down):
        normalized = str(key).lower()
        if down and normalized not in self.pressed_keys:
            send_key(normalized, True)
            self.pressed_keys.add(normalized)
        elif not down and normalized in self.pressed_keys:
            send_key(normalized, False)
            self.pressed_keys.remove(normalized)

    def poll_emulators(self):
        if not self.running:
            return
        process_names = {
            (process.info["name"] or "").lower()
            for process in psutil.process_iter(["name"])
        }
        self.launcher_status = detect_running_platforms(process_names)
        self.current_emulator = next(
            (
                emulator for emulator, executables in EMULATOR_PROCESSES.items()
                if process_names.intersection(executables)
            ),
            None,
        )
        if hasattr(self, "emulator_status") and self.emulator_status.winfo_exists():
            self.emulator_status.configure(
                text=f"Algılandı: {self.current_emulator}" if self.current_emulator else "Henüz bir emülatör algılanmadı",
                fg="#54d69a" if self.current_emulator else "#d7deec",
            )
        self._update_launcher_cards()
        self.after(2000, self.poll_emulators)

    def poll_controller(self):
        if not self.running:
            return
        controller = controller_packet(0)
        if controller is None:
            if hasattr(self, "status") and self.status.winfo_exists():
                self.status.config(text="●  Oyun kolu aranıyor", fg="#c1cadb")
            self.sidebar_controller.config(text="Kol bekleniyor", fg="#c1cadb")
        else:
            if hasattr(self, "status") and self.status.winfo_exists():
                self.status.config(text="●  Oyun kolu bağlandı", fg="#54d69a")
            self.sidebar_controller.config(text="Kol bağlandı", fg="#54d69a")
            buttons = controller.wButtons
            self.apply_button_map(buttons)
            self.apply_left_stick(controller)
        self.after(20 if controller else 250, self.poll_controller)

    def apply_button_map(self, buttons):
        mapping = [
            (XINPUT_GAMEPAD_A, "A"),
            (XINPUT_GAMEPAD_B, "B"),
            (XINPUT_GAMEPAD_X, "X"),
            (XINPUT_GAMEPAD_Y, "Y"),
            (XINPUT_GAMEPAD_LEFT_SHOULDER, "LB"),
            (XINPUT_GAMEPAD_RIGHT_SHOULDER, "RB"),
            (XINPUT_GAMEPAD_START, "Start"),
            (XINPUT_GAMEPAD_BACK, "Back"),
            (XINPUT_GAMEPAD_DPAD_UP, "DPadUp"),
            (XINPUT_GAMEPAD_DPAD_DOWN, "DPadDown"),
            (XINPUT_GAMEPAD_DPAD_LEFT, "DPadLeft"),
            (XINPUT_GAMEPAD_DPAD_RIGHT, "DPadRight"),
        ]
        for flag, name in mapping:
            key = self.profile["buttons"].get(name)
            if key:
                self.set_key_state(key, bool(buttons & flag))

    def apply_left_stick(self, controller):
        deadzone = self.profile["deadzone"]
        stick = self.profile["leftStick"]
        x = controller.sThumbLX
        y = controller.sThumbLY
        self.set_key_state(stick["left"], x < -deadzone)
        self.set_key_state(stick["right"], x > deadzone)
        self.set_key_state(stick["down"], y < -deadzone)
        self.set_key_state(stick["up"], y > deadzone)

    def stop(self):
        self.running = False
        for key in list(self.pressed_keys):
            send_key(key, False)
        self.destroy()


if __name__ == "__main__":
    save_profiles(load_profiles())
    App().mainloop()
