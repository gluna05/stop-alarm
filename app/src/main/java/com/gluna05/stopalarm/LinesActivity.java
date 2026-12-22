package com.gluna05.stopalarm;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Screen to choose a bus line first and then one of its stops. */
public class LinesActivity extends Activity {

	private EditText editSearch;
	private TextView textTitle;
	private ListView list;

	private List<Line> allLines = new ArrayList<>();
	private ArrayAdapter<Line> linesAdapter;

	// null while the user is choosing the line
	private Line line = null;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_lines);

		editSearch = findViewById(R.id.search);
		textTitle = findViewById(R.id.title);
		list = findViewById(R.id.list);

		try {
			allLines = LineReader.read(getResources().openRawResource(R.raw.lines));
		} catch (IOException e) {
			finish();
			return;
		}

		linesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
		showLines();

		editSearch.addTextChangedListener(new TextWatcher() {
			@Override
			public void onTextChanged(CharSequence text, int start, int before, int count) {
				filter();
			}

			@Override
			public void beforeTextChanged(CharSequence text, int start, int count, int after) {
			}

			@Override
			public void afterTextChanged(Editable text) {
			}
		});

		list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
			@Override
			public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
				if (line == null) {
					line = linesAdapter.getItem(position);
					showStops();
				} else {
					chooseStop(line.getStops().get(position));
				}
			}
		});
	}

	private void filter() {
		String text = editSearch.getText().toString();
		linesAdapter.clear();
		for (Line l : allLines) {
			if (l.matches(text)) linesAdapter.add(l);
		}
	}

	private void showLines() {
		line = null;
		textTitle.setText(R.string.choose_line);
		editSearch.setVisibility(View.VISIBLE);
		filter();
		list.setAdapter(linesAdapter);
	}

	private void showStops() {
		textTitle.setText(line.toString());
		editSearch.setVisibility(View.GONE);
		list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, line.getStops()));
	}

	/** Sends the stop to MainActivity, and all the stops of the line to draw it. */
	private void chooseStop(Stop stop) {
		int size = line.getStops().size();
		String[] names = new String[size];
		double[] lats = new double[size];
		double[] lons = new double[size];
		for (int i = 0; i < size; i++) {
			names[i] = line.getStops().get(i).getName();
			lats[i] = line.getStops().get(i).getLat();
			lons[i] = line.getStops().get(i).getLon();
		}

		Intent result = new Intent();
		result.putExtra("names", names);
		result.putExtra("lats", lats);
		result.putExtra("lons", lons);
		result.putExtra("name", stop.getName());
		result.putExtra("lat", stop.getLat());
		result.putExtra("lon", stop.getLon());
		setResult(RESULT_OK, result);
		finish();
	}

	/** From the stops it goes back to the lines, not to the map. */
	@Override
	public void onBackPressed() {
		if (line != null) {
			showLines();
		} else {
			super.onBackPressed();
		}
	}
}
