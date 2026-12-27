package com.controllerforeverypc;

import java.util.ArrayList;
import java.util.List;

public class AppPreferences {
    public ThemeMode theme = ThemeMode.SYSTEM;
    public boolean onlineMetadata = true;
    public List<String> manualGameExecutables = new ArrayList<>();
    public List<String> manualGameFolders = new ArrayList<>();
}
