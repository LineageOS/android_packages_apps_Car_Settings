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

package com.android.car.settings.lint.unittest

import com.android.tools.lint.detector.api.AnnotationInfo
import com.android.tools.lint.detector.api.AnnotationUsageInfo
import com.android.tools.lint.detector.api.AnnotationUsageType
import com.android.tools.lint.detector.api.AnnotationUsageType.DEFINITION
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import java.util.EnumSet
import org.jetbrains.uast.UElement

/**
 * A custom Android Lint [Detector] that flags usages of the `@SkipOnRobolectric` annotation.
 *
 * This detector flags any new additions of this annotation as a warning, prompting developers to
 * justify the exclusion or migrate the test to run successfully on Robolectric.
 *
 * @suppress [UnstableApiUsage] suppression:
 * The Android Lint API and UAST classes that used by this detector are marked as unstable but required
 * for code analysis.
 */
@Suppress("UnstableApiUsage")
class SkipOnRobolectricDetector : Detector(), SourceCodeScanner {

    override fun applicableAnnotations(): List<String> {
        return listOf(
            "com.android.car.settings.SkipOnRobolectric",
            "SkipOnRobolectric"
        )
    }

    override fun isApplicableAnnotationUsage(type: AnnotationUsageType): Boolean {
        return type == DEFINITION
    }

    override fun visitAnnotationUsage(
        context: JavaContext,
        element: UElement,
        annotationInfo: AnnotationInfo,
        usageInfo: AnnotationUsageInfo
    ) {
        // element is the UAnnotation itself for DEFINITION
        context.report(
            ISSUE,
            element,
            context.getLocation(element),
            "Do not use `@SkipOnRobolectric`. " +
                "Adding new exclusions for Robolectric tests is discouraged."
        )
    }

    companion object {
        val ISSUE = Issue.create(
            id = "SkipOnRobolectricUsage",
            briefDescription = "Disallowed @SkipOnRobolectric usage",
            explanation = "Adding new `@SkipOnRobolectric` " +
                "annotations is discouraged as it hides test failures instead of " +
                "fixing them. If this is absolutely necessary, please get approval.",
            category = Category.CORRECTNESS,
            priority = 5,
            severity = Severity.ERROR,
            implementation = Implementation(
                SkipOnRobolectricDetector::class.java,
                EnumSet.of(Scope.JAVA_FILE, Scope.TEST_SOURCES)
            )
        )
    }
}
