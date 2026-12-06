/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.settings.lint.style;

import com.android.tools.lint.client.api.UElementHandler;
import com.android.tools.lint.detector.api.Category;
import com.android.tools.lint.detector.api.Detector;
import com.android.tools.lint.detector.api.Implementation;
import com.android.tools.lint.detector.api.Issue;
import com.android.tools.lint.detector.api.JavaContext;
import com.android.tools.lint.detector.api.Scope;
import com.android.tools.lint.detector.api.Severity;

import com.intellij.psi.PsiImportStatement;
import com.intellij.psi.PsiPackageStatement;

import org.jetbrains.uast.UElement;
import org.jetbrains.uast.UImportStatement;
import org.jetbrains.uast.UQualifiedReferenceExpression;
import org.jetbrains.uast.UTypeReferenceExpression;
import org.jetbrains.uast.UastUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NoFullyQualifiedInlineVariable extends Detector implements Detector.UastScanner {

    public static final String EXEMPT_MESSAGE =
            "if your class needs disambiguation because of a name clash edge case, add it "
                    + "to the exempt list EXEMPT_FULLY_QUALIFIED_NAMES";

    public static final Set<String> EXEMPT_FULLY_QUALIFIED_NAMES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    // 1. Android & Library R classes (clash with com.android.car.settings.R)
                    "android.R",
                    "com.android.internal.R",
                    "com.android.settingslib.R",
                    "androidx.preference.R",

                    // 2. SettingsLib utilities (clash with local car settings counterparts)
                    "com.android.settingslib.bluetooth.BluetoothUtils"
            ))
    );

    public static final Issue ISSUE = Issue.create(
            "NoFullyQualifiedInlineVariable",
            "Do not use inline fully qualified names",
            "Classes and types must be imported at the top of the file rather than using "
                    + "fully qualified names inline. "
                    + EXEMPT_MESSAGE,
            Category.CORRECTNESS,
            7,
            Severity.ERROR,
            // Scope.JAVA_FILE_SCOPE includes both Java and Kotlin files via UAST.
            new Implementation(NoFullyQualifiedInlineVariable.class, Scope.JAVA_FILE_SCOPE)
    );

    private static final Pattern PACKAGE_QUALIFIED_PATTERN = Pattern.compile(
            "(?<![\\w.])((?:android|[a-z_][a-z0-9_]*(?:\\.[a-z_][a-z0-9_]*)+))"
                    + "\\.([A-Z][a-zA-Z0-9_]*)"
    );

    @Override
    public List<Class<? extends UElement>> getApplicableUastTypes() {
        return Arrays.asList(
                UTypeReferenceExpression.class,
                UQualifiedReferenceExpression.class
        );
    }

    @Override
    public UElementHandler createUastHandler(JavaContext context) {
        return new UElementHandler() {
            @Override
            public void visitTypeReferenceExpression(UTypeReferenceExpression node) {
                if (isInsideImportOrPackage(node)) {
                    return;
                }
                // Only inspect top-level type references to avoid redundant reports on sub-types
                if (UastUtils.getParentOfType(node, UTypeReferenceExpression.class) != null) {
                    return;
                }
                checkSourceForFullyQualifiedNames(context, node, node.asSourceString());
            }

            @Override
            public void visitQualifiedReferenceExpression(UQualifiedReferenceExpression node) {
                if (isInsideImportOrPackage(node)) {
                    return;
                }
                // Avoid redundant reporting if nested inside another qualified or type reference
                if (UastUtils.getParentOfType(node, UTypeReferenceExpression.class) != null) {
                    return;
                }
                if (node.getUastParent() instanceof UQualifiedReferenceExpression) {
                    return;
                }
                // Check receiver of qualified reference (e.g. pkg.Class in pkg.Class.method())
                UElement receiver = node.getReceiver();
                if (receiver != null) {
                    checkSourceForFullyQualifiedNames(context, receiver, receiver.asSourceString());
                }
            }
        };
    }

    private boolean isInsideImportOrPackage(UElement node) {
        if (node == null) {
            return false;
        }
        if (UastUtils.getParentOfType(node, UImportStatement.class) != null) {
            return true;
        }
        if (node.getSourcePsi() instanceof PsiImportStatement
                || node.getSourcePsi() instanceof PsiPackageStatement) {
            return true;
        }
        return false;
    }

    private void checkSourceForFullyQualifiedNames(
            JavaContext context, UElement node, String source) {
        if (source == null || source.isEmpty()) {
            return;
        }
        Matcher matcher = PACKAGE_QUALIFIED_PATTERN.matcher(source);
        Set<String> seen = new HashSet<>();
        while (matcher.find()) {
            String fqn = matcher.group(0);
            String simpleClassName = matcher.group(2);
            if (simpleClassName.endsWith("Flags") || EXEMPT_FULLY_QUALIFIED_NAMES.contains(fqn)) {
                continue;
            }
            if (seen.add(fqn)) {
                context.report(
                        ISSUE,
                        node,
                        context.getLocation(node),
                        "Do not use fully qualified name `" + fqn + "`; import it on top instead. "
                                + EXEMPT_MESSAGE
                );
            }
        }
    }
}
