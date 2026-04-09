/*
 * Copyright (C) 2019 Intel Corporation
 *
 * SPDX-License-Identifier: Apache-2.0
 *
 */
package org.opendroneid.android.app;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import org.opendroneid.android.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class OpenSourceNoticesActivity extends AppCompatActivity {
    private static final String TAG = OpenSourceNoticesActivity.class.getSimpleName();
    private static final String[] NOTICE_FILES = {
            "Readme.txt",
            "Attributions.txt",
            "LICENSE-2.0.txt"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_open_source_notices);
        setTitle(R.string.open_source_licenses_title);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        TextView noticesText = findViewById(R.id.open_source_notices_text);
        noticesText.setText(buildNoticeText());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @NonNull
    private CharSequence buildNoticeText() {
        StringBuilder sb = new StringBuilder();
        for (String noticeFile : NOTICE_FILES) {
            String content = readAssetText(noticeFile).trim();
            if (content.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("\n\n----------------------------------------\n\n");
            }
            sb.append(content);
        }

        if (sb.length() == 0) {
            sb.append(getString(R.string.open_source_licenses_load_failed));
        }
        return sb.toString();
    }

    @NonNull
    private String readAssetText(@NonNull String fileName) {
        StringBuilder content = new StringBuilder();
        try (InputStream inputStream = getAssets().open(fileName);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append('\n');
            }
        } catch (IOException e) {
            Log.e(TAG, "Failed to read open source notice file: " + fileName, e);
            return "";
        }

        return content.toString();
    }
}