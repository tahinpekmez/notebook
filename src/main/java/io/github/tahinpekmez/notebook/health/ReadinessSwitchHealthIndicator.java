package io.github.tahinpekmez.notebook.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Bozuk sürüm demosu için. READINESS_FORCE_FAIL=true olduğunda yalnızca readiness başarısız olur;
 * uygulama çalışmaya devam eder ve liveness etkilenmez.
 */
@Component
public class ReadinessSwitchHealthIndicator implements HealthIndicator {

    private final boolean forceFail;

    public ReadinessSwitchHealthIndicator(@Value("${notebook.readiness.force-fail}") boolean forceFail) {
        this.forceFail = forceFail;
    }

    @Override
    public Health health() {
        return forceFail ? Health.down().build() : Health.up().build();
    }
}
