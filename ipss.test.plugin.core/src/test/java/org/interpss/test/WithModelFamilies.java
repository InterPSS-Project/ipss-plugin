package org.interpss.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;

import com.interpss.dstab.controller.equation.DynModelSelector;

/** Select model families for each test, including inherited cases and fixture setup. */
@Inherited
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(WithModelFamilies.Selection.class)
public @interface WithModelFamilies {
    String value();

    final class Selection implements BeforeEachCallback, AfterEachCallback {
        private static final ExtensionContext.Namespace KEY =
                ExtensionContext.Namespace.create(WithModelFamilies.class);

        @Override public void beforeEach(ExtensionContext context) {
            String types = context.getRequiredTestClass().getAnnotation(WithModelFamilies.class).value();
            context.getStore(KEY).put(Selection.class, DynModelSelector.withFamilies(types));
        }

        @Override public void afterEach(ExtensionContext context) {
            var scope = context.getStore(KEY).remove(Selection.class, DynModelSelector.Scope.class);
            if (scope != null) scope.close();
        }
    }
}
