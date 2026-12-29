@AppModule(
        name = "metrics",
        allowedDependencies = {"privacy", "session.rooms", "asrorchestration"},
        exposedPackages = {"com.vetassistant.metrics.."})
package com.vetassistant.metrics;

import com.vetassistant.AppModule;
