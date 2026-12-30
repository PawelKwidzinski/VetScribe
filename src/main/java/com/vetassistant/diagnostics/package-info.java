@AppModule(
        name = "diagnostics",
        allowedDependencies = {"asrorchestration", "config.tls"},
        exposedPackages = {"com.vetassistant.diagnostics.."})
package com.vetassistant.diagnostics;

import com.vetassistant.AppModule;
