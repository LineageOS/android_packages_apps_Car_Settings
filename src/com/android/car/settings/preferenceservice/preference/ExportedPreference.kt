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
package com.android.car.settings.preferenceservice.preference

import com.android.settingslib.datastore.KeyValueStore

/**
 * Holds the metadata and store for an exported preference.
 *
 * TODO(b/543528387) have this class directly implement BasePreferenceMetadata, and only have it declare
 * val storage KeyValueStore, because this is an Interface class. This is the phone settings pattern
 * and we misused it in CarSettings.
 */
interface ExportedPreference {
    /**
     * Returns the metadata of the preference.
     */
    val metadata: BasePreferenceMetadata

    /**
     * Returns the storage of the preference.
     * TODO(b/543528804) use BaseKeyValueStore instead.
     */
    val storage: KeyValueStore

    val key: String
        get() = metadata.key
}
