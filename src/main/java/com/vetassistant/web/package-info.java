@AppModule(
        name = "web",
        allowedDependencies = {
            "consent",
            "audioingest",
            "asrorchestration",
            "notegeneration",
            "metrics",
            "dictionary",
            "session.rooms",
            "privacy",
            "config.tls"
        },
        exposedPackages = {"com.vetassistant.web.."})
package com.vetassistant.web;

import com.vetassistant.AppModule;
