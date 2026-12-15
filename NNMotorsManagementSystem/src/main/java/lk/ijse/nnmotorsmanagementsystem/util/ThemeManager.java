package lk.ijse.nnmotorsmanagementsystem.util;

import java.net.URL;
import java.util.prefs.Preferences;
import javafx.scene.Parent;
import javafx.scene.Scene;

public final class ThemeManager {

    private static final String THEME_PREFERENCE = "darkThemeEnabled";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(ThemeManager.class);

    private ThemeManager() {
    }

    public static void apply(Scene scene) {
        Parent root = scene.getRoot();
        boolean dark = PREFERENCES.getBoolean(THEME_PREFERENCE, false);
        root.getStyleClass().removeAll("theme-light", "theme-dark");
        root.getStyleClass().add(dark ? "theme-dark" : "theme-light");

        URL baseStyles = ThemeManager.class.getResource("/style.css");
        URL themeStyles = ThemeManager.class.getResource(dark ? "/dark-theme.css" : "/light-theme.css");
        if (baseStyles == null || themeStyles == null) {
            throw new IllegalStateException("Application stylesheets are missing from the classpath.");
        }
        scene.getStylesheets().setAll(baseStyles.toExternalForm(), themeStyles.toExternalForm());
    }

    public static void toggle(Scene scene) {
        boolean dark = !PREFERENCES.getBoolean(THEME_PREFERENCE, false);
        PREFERENCES.putBoolean(THEME_PREFERENCE, dark);
        apply(scene);
    }
}
