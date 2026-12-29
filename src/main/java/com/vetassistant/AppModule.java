package com.vetassistant;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Declares the dependency contract for one modular-monolith package. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PACKAGE)
public @interface AppModule {
    String name();

    String[] allowedDependencies() default {};

    String[] exposedPackages() default {};
}
