package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.platform.LocalUriHandler
import org.spotube.spotube.modules.settings.SettingsViewModel
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxHeart2

internal fun LazyListScope.supportSection(
    settings: UserSettings,
    settingsViewModel: SettingsViewModel,
    includeHeader: Boolean = true
) {
    if (includeHeader) {
        settingsSectionHeader("О приложении")
    }
    settingsSectionCard(
        items = listOf(
            {
                val uriHandler = LocalUriHandler.current
                SettingCardItem(
                    title = "Автор сборки: MadMurk",
                    subtitle = "GitHub: MadMurk-maker/spotube (на базе открытого движка Spotube, AGPLv3)",
                    icon = {
                        SettingsItemIcon(
                            imageVector = Iconsax.IconsaxHeart2,
                            contentDescription = "Автор сборки: MadMurk"
                        )
                    },
                    onClick = {
                        runCatching {
                            uriHandler.openUri("https://github.com")
                        }
                    }
                )
            }
        )
    )
}
