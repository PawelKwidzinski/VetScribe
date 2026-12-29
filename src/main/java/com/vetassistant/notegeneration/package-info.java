@AppModule(
        name = "notegeneration",
        allowedDependencies = {
            "privacy",
            "session.rooms",
            "asrorchestration",
            "config.tls",
            "metrics",
            "audioingest"
        },
        exposedPackages = {"com.vetassistant.notegeneration.."})
package com.vetassistant.notegeneration;

import com.vetassistant.AppModule;
