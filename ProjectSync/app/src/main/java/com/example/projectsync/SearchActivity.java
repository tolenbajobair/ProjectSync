package com.example.projectsync;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    private static final int[] DATE_RANGES = {0, 7, 30, 365};

    private ProjectFeed feed;
    private TextInputEditText keyword;
    private Spinner field, date;
    private List<String> fields;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_search);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        ProjectNavigation.bind(this, R.id.nav_search);
        keyword = findViewById(R.id.searchKeyword);
        field = findViewById(R.id.searchField);
        date = findViewById(R.id.searchDate);
        feed = new ProjectFeed(this);

        fields = new ArrayList<>();
        fields.add(getString(R.string.any_field));
        fields.addAll(Arrays.asList(getResources().getStringArray(R.array.project_fields)));
        setOptions(field, fields);
        setOptions(date, Arrays.asList(getResources().getStringArray(R.array.search_dates)));

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateResults();
            }

            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        field.setOnItemSelectedListener(filterListener);
        date.setOnItemSelectedListener(filterListener);
        keyword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                updateResults();
            }
            @Override public void afterTextChanged(Editable text) { }
        });
        findViewById(R.id.clearFilters).setOnClickListener(v -> {
            field.setSelection(0);
            date.setSelection(0);
            keyword.setText("");
            updateResults();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateResults();
        feed.start();
    }

    @Override
    protected void onStop() {
        feed.stop();
        super.onStop();
    }

    private void setOptions(Spinner spinner, List<String> options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void updateResults() {
        int fieldPosition = field.getSelectedItemPosition();
        int datePosition = date.getSelectedItemPosition();
        String selectedField = fieldPosition > 0 ? fields.get(fieldPosition) : "";
        String text = keyword.getText() == null ? "" : keyword.getText().toString();
        int days = datePosition > 0 ? DATE_RANGES[datePosition] : 0;
        feed.setSearch(new ProjectSearch(text, selectedField, days, System.currentTimeMillis()));
    }
}
