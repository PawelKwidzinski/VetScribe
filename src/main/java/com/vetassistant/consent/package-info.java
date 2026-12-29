@AppModule(
        name = "consent",
        allowedDependencies = {"privacy", "session.rooms"},
        exposedPackages = {"com.vetassistant.consent.."})
package com.vetassistant.consent;

import com.vetassistant.AppModule;
