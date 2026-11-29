package mealplanner.menu;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
class SettingsController {

    private final SettingsRepository settings;

    SettingsController(SettingsRepository settings) {
        this.settings = settings;
    }

    @GetMapping
    HouseholdSettings get() {
        return settings.load();
    }

    @PutMapping
    HouseholdSettings put(@RequestBody HouseholdSettings updated) {
        settings.save(updated);
        return settings.load();
    }
}
