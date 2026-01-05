package com.example.myapplication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.core.view.GravityCompat;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.navigation.NavigationView;
import com.example.myapplication.databinding.FragmentHomeBinding;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;


public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";
    private FragmentHomeBinding binding;
    private android.widget.TextView stickyTemps;

    // Format an ISO8601 datetime (e.g. 2024-12-31T13:00:00+00:00) to a 12-hour time like "1:00 PM"
    private String formatTo12Hour(String iso) {
        if (iso == null) return "";
        int t = iso.indexOf('T');
        if (t == -1) return iso;
        // strip timezone suffix (+/- or Z)
        int end = iso.indexOf('+', t);
        if (end == -1) end = iso.indexOf('-', t+1);
        if (end == -1) end = iso.length();
        String timePart = iso.substring(t+1, Math.min(end, iso.length()));
        if (timePart.endsWith("Z")) timePart = timePart.substring(0, timePart.length()-1);
        String hhmm = timePart.length() >= 5 ? timePart.substring(0,5) : timePart;
        String[] parts = hhmm.split(":");
        int hh = 0; int mm = 0;
        try { hh = Integer.parseInt(parts[0]); mm = Integer.parseInt(parts[1]); } catch (Exception ex) { }
        String ampm = hh >= 12 ? "PM" : "AM";
        int h12 = hh % 12; if (h12 == 0) h12 = 12;
        return String.valueOf(h12) + ":" + String.format("%02d", mm) + " " + ampm;
    }

    // Format an ISO8601 start/end pair into a header like "Monday 1:00 PM - 2:00 PM" or "Monday 1:00 PM"
    private String formatDayTimeRange(String startIso, String endIso) {
        if (startIso == null || startIso.isEmpty()) return "Time unknown";
        try {
            java.text.SimpleDateFormat parser = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US);
            java.util.Date dStart = parser.parse(startIso);
            String dayName = new java.text.SimpleDateFormat("EEEE", java.util.Locale.US).format(dStart);
            String startTime = new java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(dStart);
            if (endIso != null && !endIso.isEmpty()) {
                java.util.Date dEnd;
                try { dEnd = parser.parse(endIso); }
                catch (Exception ex) { dEnd = null; }
                if (dEnd != null) {
                    String endTime = new java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(dEnd);
                    return dayName + " " + startTime + " - " + endTime;
                }
            }
            return dayName + " " + startTime;
        } catch (Exception ex) {
            // fallback: try to extract date/day using substring
            int t = startIso.indexOf('T');
            String datePart = t != -1 && startIso.length() >= 10 ? startIso.substring(0,10) : startIso;
            String startTime = formatTo12Hour(startIso);
            return datePart + " " + startTime;
        }
    }

    private String formatHourLabel(String iso) {
        if (iso == null || iso.isEmpty()) return "";
        try {
            java.text.SimpleDateFormat parser = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US);
            java.util.Date d = parser.parse(iso);
            String dayAbbrev = new java.text.SimpleDateFormat("EEE", java.util.Locale.US).format(d);
            String hour = new java.text.SimpleDateFormat("h a", java.util.Locale.US).format(d);
            return dayAbbrev + " " + hour;
        } catch (Exception ex) {
            // fallback to minutes-precision then drop minutes
            String t = formatTo12Hour(iso);
            if (t == null) return "";
            String[] parts = t.split(" ");
            if (parts.length >= 2) {
                String time = parts[0];
                String ampm = parts[1];
                String hour = time.split(":")[0];
                // fallback day abbreviation from date portion (YYYY-MM-DD) -> use first 3 chars as a rough abbrev
                int idx = iso.indexOf('T');
                String datePart = idx != -1 && iso.length() >= 10 ? iso.substring(0,10) : "";
                String dayAbbrev = datePart.length() >= 3 ? datePart.substring(0,3) : "";
                return dayAbbrev + " " + hour + " " + ampm;
            }
            return t;
        }
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    private void showPage(int page) {
        // 0 currently, 1 hourly, 2 daily
        binding.scrollCurrent.setVisibility(page == 0 ? View.VISIBLE : View.GONE);
        binding.scrollHourly.setVisibility(page == 1 ? View.VISIBLE : View.GONE);
        binding.scrollDaily.setVisibility(page == 2 ? View.VISIBLE : View.GONE);
        if (stickyTemps != null) {
            stickyTemps.setVisibility(page == 2 ? View.VISIBLE : View.GONE);
            android.view.View pages = binding.getRoot().findViewById(R.id.pages_container);
            if (pages != null) {
                if (page == 2) {
                    int stickyH = stickyTemps.getHeight();
                    if (stickyH <= 0) stickyH = stickyTemps.getMeasuredHeight();
                    pages.setPadding(pages.getPaddingLeft(), stickyH, pages.getPaddingRight(), pages.getPaddingBottom());
                } else {
                    pages.setPadding(pages.getPaddingLeft(), 0, pages.getPaddingRight(), pages.getPaddingBottom());
                }
            }
        }
    }

    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        DrawerLayout drawer = binding.getRoot().findViewById(R.id.drawer_layout);
        NavigationView nav = binding.getRoot().findViewById(R.id.nav_view);
        if (nav != null) {
            nav.setNavigationItemSelectedListener(menuItem -> {
                int id = menuItem.getItemId();
                if (id == R.id.nav_current) showPage(0);
                else if (id == R.id.nav_hourly) showPage(1);
                else if (id == R.id.nav_daily) showPage(2);
                if (drawer != null) drawer.closeDrawers();
                return true;
            });
        }

        // toolbar hamburger
        Toolbar toolbar = binding.getRoot().findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationIcon(android.R.drawable.ic_menu_sort_by_size);
            toolbar.setNavigationOnClickListener(v -> { if (drawer != null) drawer.openDrawer(GravityCompat.START); });
        }

        // wire FAB to open drawer
        if (binding.fabHome != null) {
            binding.fabHome.setOnClickListener(v -> {
                if (drawer != null) drawer.openDrawer(GravityCompat.START);
            });
        }

        // create sticky temperatures view and add to coordinator so it doesn't scroll with content
        androidx.coordinatorlayout.widget.CoordinatorLayout coord = binding.getRoot().findViewById(R.id.coordinator_layout);
        stickyTemps = new android.widget.TextView(getContext());
        stickyTemps.setBackgroundColor(Color.parseColor("#FFFFFF"));
        stickyTemps.setTextColor(Color.DKGRAY);
        stickyTemps.setPadding(16,8,16,8);
        stickyTemps.setElevation(16f);
        stickyTemps.setVisibility(View.GONE);
        stickyTemps.setClickable(false);
        stickyTemps.setFocusable(false);
        // try adding sticky view to the activity content root so it doesn't scroll with fragment content
        ViewGroup activityRoot = null;
        if (getActivity() != null) activityRoot = (ViewGroup)getActivity().findViewById(android.R.id.content);
        if (activityRoot != null) {
            android.widget.FrameLayout.LayoutParams flp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.TOP);
            flp.setMargins(0,0,0,0);
            stickyTemps.setLayoutParams(flp);
            activityRoot.addView(stickyTemps);
            activityRoot.post(() -> {
                android.view.View toolbarView = binding.getRoot().findViewById(R.id.toolbar);
                android.view.View loc = binding.getRoot().findViewById(R.id.location_text);
                int y = 0;
                if (toolbarView != null) y += toolbarView.getHeight();
                if (loc != null) y += loc.getHeight();
                flp.topMargin = y;
                stickyTemps.setLayoutParams(flp);
                stickyTemps.bringToFront();
                stickyTemps.setTranslationZ(10000f);

                // ensure fragment scrollable content is padded so sticky stays visible
                android.view.View pages = binding.getRoot().findViewById(R.id.pages_container);
                if (pages != null) {
                    int stickyH = stickyTemps.getHeight();
                    if (stickyH <= 0) stickyH = stickyTemps.getMeasuredHeight();
                    pages.setPadding(pages.getPaddingLeft(), stickyH, pages.getPaddingRight(), pages.getPaddingBottom());
                }
            });
        } else if (coord != null) {
            androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams splp = new androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            splp.gravity = android.view.Gravity.TOP;
            splp.setMargins(0,0,0,0);
            stickyTemps.setLayoutParams(splp);
            coord.addView(stickyTemps);
            // position below toolbar and location text once layout happens; use topMargin so it doesn't move with scrolling
            coord.post(() -> {
                android.view.View toolbarView = binding.getRoot().findViewById(R.id.toolbar);
                android.view.View loc = binding.getRoot().findViewById(R.id.location_text);
                int y = 0;
                if (toolbarView != null) y += toolbarView.getHeight();
                if (loc != null) y += loc.getHeight();
                splp.topMargin = y;
                stickyTemps.setLayoutParams(splp);
                stickyTemps.bringToFront();
                stickyTemps.setTranslationZ(10000f);
            });
        }

        // open drawer on launch so navigation is visible
        binding.getRoot().post(() -> { if (drawer != null) drawer.openDrawer(GravityCompat.START); });

        // Use the new NWS ViewModel
        NwsWeatherViewModel vm = new androidx.lifecycle.ViewModelProvider(this).get(NwsWeatherViewModel.class);

        vm.getData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            float density = getResources().getDisplayMetrics().density;

            // header
            String locationText = "";
            if (result.city != null && result.state != null) locationText = result.city + ", " + result.state;
            else if (result.point != null && result.point.properties != null) locationText = "Office: " + result.point.properties.office + " grid: " + result.point.properties.gridId;
            binding.locationText.setText(locationText);

            // currently
            String currentText = "";
            if (result.current != null && result.current.properties != null) {
                String desc = result.current.properties.textDescription == null ? "" : result.current.properties.textDescription;
                int idx = desc.indexOf('\n'); if (idx != -1) desc = desc.substring(0, idx);
                // ensure displayed current temperature is in Fahrenheit
                String tempPart = "";
                if (result.current.properties.temperature != null) {
                    String rawVal = String.valueOf(result.current.properties.temperature.value);
                    String rawUnit = result.current.properties.temperature.unitCode == null ? "" : result.current.properties.temperature.unitCode;
                    try {
                        double v = Double.parseDouble(rawVal);
                        if (rawUnit.toLowerCase().contains("c")) { v = v * 9.0/5.0 + 32.0; }
                        int vi = (int)Math.round(v);
                        tempPart = "\n" + vi + "F";
                    } catch (Exception ex) {
                        tempPart = "\n" + rawVal + rawUnit;
                    }
                }
                currentText = desc + tempPart;
            }
            binding.currentText.setText(currentText.isEmpty() ? "No current observation" : currentText.trim());

            // forecast/station
            String forecastText = "";
            if (result.daily != null && result.daily.properties != null && result.daily.properties.periods != null && !result.daily.properties.periods.isEmpty()) {
                forecastText = result.daily.properties.periods.get(0).name + ": " + result.daily.properties.periods.get(0).shortForecast;
            }
            binding.forecastText.setText(forecastText);

            // hourly: render each as a bordered item with Forecasted Time and Condition
            android.widget.LinearLayout hourlyList = binding.getRoot().findViewById(R.id.hourly_list);
            int periodCount = (result.hourly != null && result.hourly.properties != null && result.hourly.properties.periods != null) ? result.hourly.properties.periods.size() : 0;
            android.util.Log.d(TAG, "hourlyPeriods=" + periodCount + " hourlyListNull=" + (hourlyList==null));
            if (hourlyList != null) hourlyList.removeAllViews();
            if (periodCount > 0) {
                Gson g = new Gson();
                // density declared above
                for (int i = 0; i < periodCount; i++) {
                    Object pObj = result.hourly.properties.periods.get(i);
                    try {
                        JsonObject p = g.toJsonTree(pObj).getAsJsonObject();
                        String shortF = p.has("shortForecast") && !p.get("shortForecast").isJsonNull() ? p.get("shortForecast").getAsString() : "";
                        String temp = p.has("temperature") && !p.get("temperature").isJsonNull() ? p.get("temperature").getAsString() : "";
                        String unit = p.has("temperatureUnit") && !p.get("temperatureUnit").isJsonNull() ? p.get("temperatureUnit").getAsString() : "";
                        int hr = i + 1;

                        android.widget.LinearLayout item = new android.widget.LinearLayout(getContext());
                        item.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                        item.setBackground(androidx.core.content.ContextCompat.getDrawable(getContext(), R.drawable.hourly_item_bg));
                        int pad = (int)(8 * density);
                        item.setPadding(pad, pad, pad, pad);

                        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.setMargins(0, 0, 0, (int)(8 * density));

                        // left temp column (10% of width), full height of card and always visible when collapsed
                        android.widget.TextView tempLeft = new android.widget.TextView(getContext());
                        tempLeft.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                        tempLeft.setTextSize(18f);
                        tempLeft.setTextColor(android.graphics.Color.DKGRAY);
                        tempLeft.setGravity(android.view.Gravity.CENTER);
                        String tempText = (temp == null || temp.isEmpty()) ? "" : (temp + unit);
                        tempLeft.setText(tempText);
                        item.addView(tempLeft);

                        // right content column (remaining 90%)
                        android.widget.LinearLayout rightCol = new android.widget.LinearLayout(getContext());
                        rightCol.setOrientation(android.widget.LinearLayout.VERTICAL);
                        rightCol.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 9f));

                        String sStart = p.has("startTime") && !p.get("startTime").isJsonNull() ? p.get("startTime").getAsString() : "";
                        String sEnd = p.has("endTime") && !p.get("endTime").isJsonNull() ? p.get("endTime").getAsString() : "";

                        android.widget.TextView header = new android.widget.TextView(getContext());
                        header.setTypeface(null, android.graphics.Typeface.BOLD);
                        try {
                            java.text.SimpleDateFormat parser = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US);
                            java.util.Date d = parser.parse(sStart);
                            String dayAbbrev = new java.text.SimpleDateFormat("EEE", java.util.Locale.US).format(d);
                            String dayNum = new java.text.SimpleDateFormat("d", java.util.Locale.US).format(d);
                            String time = formatTo12Hour(sStart);
                            header.setText(dayAbbrev + ", " + dayNum + ", " + time);
                        } catch (Exception ex) {
                            header.setText(formatDayTimeRange(sStart, sEnd));
                        }
                        header.setClickable(true);
                        rightCol.addView(header);

                        // always-visible short forecast
                        android.widget.TextView shortTv = new android.widget.TextView(getContext());
                        shortTv.setText("Short Forecast: " + shortF);
                        rightCol.addView(shortTv);

                        // hidden details container (expanded on tap)
                        android.widget.LinearLayout details = new android.widget.LinearLayout(getContext());
                        details.setOrientation(android.widget.LinearLayout.VERTICAL);
                        details.setVisibility(View.GONE);

                        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : p.entrySet()) {
                            String key = entry.getKey();
                            // skip name, detailedForecast, number and shortForecast fields for hourly cards
                            if ("name".equals(key) || "detailedForecast".equals(key) || "number".equals(key) || "shortForecast".equals(key)) continue;
                            android.widget.TextView tv = new android.widget.TextView(getContext());
                            com.google.gson.JsonElement val = entry.getValue();
                            String valStr;
                            if (val == null || val.isJsonNull()) valStr = "";
                            else if (val.isJsonPrimitive()) valStr = val.getAsJsonPrimitive().getAsString();
                            else valStr = val.toString();
                            tv.setText(key + ": " + valStr);
                            details.addView(tv);
                        }

                        // toggle expand/collapse when header tapped
                        header.setOnClickListener(v -> {
                            details.setVisibility(details.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                        });

                        rightCol.addView(details);
                        item.addView(rightCol);
                        if (hourlyList != null) hourlyList.addView(item, lp);

                    } catch (Exception ex) {
                        android.util.Log.d(TAG, "hourly item parse failed: " + ex.getMessage());
                    }
                }
            } else {
                android.widget.TextView noData = new android.widget.TextView(getContext());
                noData.setText("No hourly data");
                if (hourlyList != null) hourlyList.addView(noData);
            }

            // daily: render similar bordered items
            android.widget.LinearLayout dailyList = binding.getRoot().findViewById(R.id.daily_list);
            if (dailyList != null) dailyList.removeAllViews();

            // build a summary list of temperatures for the daily graph (one value per daily period)
            java.util.List<Integer> allTemps = new java.util.ArrayList<>();
            java.util.List<String> allLabels = new java.util.ArrayList<>();
            if (result.daily != null && result.daily.properties != null && result.daily.properties.periods != null) {
                for (Object pObjTmp : result.daily.properties.periods) {
                    try {
                        JsonObject pj = new Gson().toJsonTree(pObjTmp).getAsJsonObject();
                        if (pj.has("temperature") && !pj.get("temperature").isJsonNull()) {
                            try { allTemps.add(Integer.parseInt(pj.get("temperature").getAsString())); } catch (Exception ex) { }
                        }
                        // collect startTime labels (hour only) to display under each point
                        if (pj.has("startTime") && !pj.get("startTime").isJsonNull()) {
                            String st = pj.get("startTime").getAsString();
                            allLabels.add(formatHourLabel(st));
                        } else {
                            allLabels.add("");
                        }
                    } catch (Exception ex) { 
                        // keep lists in sync
                        allLabels.add("");
                    }
                }
            }

            int minYVal = 0; int maxYVal = 0;

            if (!allTemps.isEmpty()) {
                int minT = Integer.MAX_VALUE, maxT = Integer.MIN_VALUE;
                for (int t: allTemps) { if (t < minT) minT = t; if (t > maxT) maxT = t; }
                minYVal = minT - 5;
                maxYVal = maxT + 5;

                // update sticky temperature summary
                String unit = "";
                // attempt to get a unit from the first daily period
                try {
                    if (result.daily.properties.periods.size() > 0) {
                        JsonObject first = new Gson().toJsonTree(result.daily.properties.periods.get(0)).getAsJsonObject();
                        if (first.has("temperatureUnit") && !first.get("temperatureUnit").isJsonNull()) unit = first.get("temperatureUnit").getAsString();
                    }
                } catch (Exception ex) { }
                if (stickyTemps != null) {
                    stickyTemps.setText("Min: " + minT + unit + "   Max: " + maxT + unit);
                    stickyTemps.setVisibility(View.VISIBLE);
                    // ensure pages_container is padded after sticky measured height
                    stickyTemps.post(() -> {
                        int stickyH = stickyTemps.getHeight();
                        if (stickyH <= 0) stickyH = stickyTemps.getMeasuredHeight();
                        android.view.View pages = binding.getRoot().findViewById(R.id.pages_container);
                        if (pages != null) pages.setPadding(pages.getPaddingLeft(), stickyH, pages.getPaddingRight(), pages.getPaddingBottom());
                    });
                }

                // create a horizontal layout with fixed Y-label columns and a scrollable center graph
                DailyTempGraphView graph = new DailyTempGraphView(getContext());
                graph.setData(allTemps, allLabels, minYVal, maxYVal);
                // density declared above
                int graphHeightDp = 144;
                int graphWidth = Math.max((int)(300 * density), (int)(allTemps.size() * 120 * density * 1.5f));
                android.widget.LinearLayout hcontainer = new android.widget.LinearLayout(getContext());
                hcontainer.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                hcontainer.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(graphHeightDp * density)));

                int gridLines = 4;
                // center scrollable bar graph (full width)
                android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(getContext());
                hsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
                hsv.setHorizontalScrollBarEnabled(false);
                android.widget.LinearLayout.LayoutParams glp = new android.widget.LinearLayout.LayoutParams(graphWidth, (int)(graphHeightDp * density));
                graph.setLayoutParams(glp);
                hsv.addView(graph);
                android.widget.FrameLayout holder = new android.widget.FrameLayout(getContext());
                holder.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(graphHeightDp * density)));
                holder.addView(hsv);
                if (dailyList != null) dailyList.addView(holder);
            }
            if (result.daily != null && result.daily.properties != null && result.daily.properties.periods != null) {
                Gson g = new Gson();
                for (int i = 0; i < result.daily.properties.periods.size(); i++) {
                    Object pObj = result.daily.properties.periods.get(i);
                    try {
                        JsonObject p = g.toJsonTree(pObj).getAsJsonObject();
                        String name = p.has("name") && !p.get("name").isJsonNull() ? p.get("name").getAsString() : "";
                        String start = p.has("startTime") && !p.get("startTime").isJsonNull() ? p.get("startTime").getAsString() : "";
                        String shortF = p.has("shortForecast") && !p.get("shortForecast").isJsonNull() ? p.get("shortForecast").getAsString() : "";
                        String temp = p.has("temperature") && !p.get("temperature").isJsonNull() ? p.get("temperature").getAsString() : "";
                        String unit = p.has("temperatureUnit") && !p.get("temperatureUnit").isJsonNull() ? p.get("temperatureUnit").getAsString() : "";

                        android.widget.LinearLayout item = new android.widget.LinearLayout(getContext());
                        item.setOrientation(android.widget.LinearLayout.VERTICAL);
                        item.setBackground(androidx.core.content.ContextCompat.getDrawable(getContext(), R.drawable.hourly_item_bg));
                        int pad = (int)(8 * density);
                        item.setPadding(pad, pad, pad, pad);

                        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.setMargins(0, 0, 0, (int)(8 * density));

                        android.widget.TextView header = new android.widget.TextView(getContext());
                        header.setTypeface(null, android.graphics.Typeface.BOLD);
                        String timeLabel = name.isEmpty() ? start : name + (start.isEmpty() ? "" : " (" + start + ")");
                        header.setText("Forecasted Time: " + timeLabel);
                        header.setClickable(true);
                        item.addView(header);

                        // always-visible short forecast
                        android.widget.TextView shortTv = new android.widget.TextView(getContext());
                        shortTv.setText("Short Forecast: " + shortF);
                        item.addView(shortTv);

                        // hidden details container (expanded on tap)
                        android.widget.LinearLayout details = new android.widget.LinearLayout(getContext());
                        details.setOrientation(android.widget.LinearLayout.VERTICAL);
                        details.setVisibility(View.GONE);

                        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : p.entrySet()) {
                            String key = entry.getKey();
                            // skip number and shortForecast fields for daily cards
                            if ("number".equals(key) || "shortForecast".equals(key)) continue;
                            android.widget.TextView tv = new android.widget.TextView(getContext());
                            com.google.gson.JsonElement val = entry.getValue();
                            String valStr;
                            if (val == null || val.isJsonNull()) valStr = "";
                            else if (val.isJsonPrimitive()) valStr = val.getAsJsonPrimitive().getAsString();
                            else valStr = val.toString();
                            tv.setText(key + ": " + valStr);
                            details.addView(tv);
                        }

                        // toggle expand/collapse when header tapped
                        header.setOnClickListener(v -> {
                            details.setVisibility(details.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                        });

                        item.addView(details);

                        // Create a single 'By Hour' collapsible list containing hourly entries that fall within this daily period
                        android.widget.TextView byHourHeader = new android.widget.TextView(getContext());
                        byHourHeader.setTypeface(null, android.graphics.Typeface.BOLD);
                        byHourHeader.setText("By Hour");
                        byHourHeader.setClickable(true);
                        android.widget.LinearLayout byHourList = new android.widget.LinearLayout(getContext());
                        byHourList.setOrientation(android.widget.LinearLayout.VERTICAL);
                        byHourList.setVisibility(View.GONE);

                        // determine end time for this daily period (next period startTime if available)
                        String dailyStart = start;
                        String dailyEnd = null;
                        if (i + 1 < result.daily.properties.periods.size()) {
                            Object nextP = result.daily.properties.periods.get(i+1);
                            try {
                                JsonObject np = g.toJsonTree(nextP).getAsJsonObject();
                                if (np.has("startTime") && !np.get("startTime").isJsonNull()) dailyEnd = np.get("startTime").getAsString();
                            } catch (Exception ex) { dailyEnd = null; }
                        }
                        if (dailyEnd == null) {
                            // fallback: use the date portion + end of day
                            String dayDate = dailyStart.length() >= 10 ? dailyStart.substring(0,10) : null;
                            dailyEnd = dayDate != null ? dayDate + "T23:59:59" : dailyStart;
                        }

                        // set header to the formatted timeframe for this daily card
                        try {
                            String df = formatTo12Hour(dailyStart) + " - " + formatTo12Hour(dailyEnd);
                            header.setText(df);
                        } catch (Exception ex) { /* ignore formatting errors */ }

                        boolean hasAny = false;
                        java.util.List<Integer> hourTemps = new java.util.ArrayList<>();
                        java.util.List<String> hourLabels = new java.util.ArrayList<>();
                        if (result.hourly != null && result.hourly.properties != null && result.hourly.properties.periods != null) {
                            for (Object hObj : result.hourly.properties.periods) {
                                try {
                                    JsonObject hp = g.toJsonTree(hObj).getAsJsonObject();
                                    if (!hp.has("startTime") || hp.get("startTime").isJsonNull()) continue;
                                    String hStart = hp.get("startTime").getAsString();
                                    // include if hourly start is within [dailyStart, dailyEnd)
                                    if (hStart.compareTo(dailyStart) >= 0 && hStart.compareTo(dailyEnd) < 0) {
                                        // build row showing hour, temp and short forecast
                                        // format start time to 12-hour (e.g. "1:00 PM")
                                        String hTimeLabel = formatTo12Hour(hStart);
                                        String tempH = hp.has("temperature") && !hp.get("temperature").isJsonNull() ? hp.get("temperature").getAsString() : "";
                                        String unitH = hp.has("temperatureUnit") && !hp.get("temperatureUnit").isJsonNull() ? hp.get("temperatureUnit").getAsString() : "";
                                        String shortfH = hp.has("shortForecast") && !hp.get("shortForecast").isJsonNull() ? hp.get("shortForecast").getAsString() : "";
                                        android.widget.TextView row = new android.widget.TextView(getContext());
                                        row.setText(hTimeLabel + " - " + (tempH.isEmpty() ? "" : (tempH + unitH)) + (shortfH.isEmpty() ? "" : " - " + shortfH));
                                        byHourList.addView(row);
                                        // accumulate for small graph
                                        try { hourTemps.add(Integer.parseInt(tempH)); } catch (Exception ex) { /* ignore parse errors */ hourTemps.add(0); }
                                        hourLabels.add(formatHourLabel(hStart));
                                        hasAny = true;
                                    }
                                } catch (Exception ex) { /* ignore malformed hourly item */ }
                            }
                        }

                        if (hasAny) {
                            // add a small scrollable graph summarizing the hourly temps for this daily period
                            try {
                                int minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
                                for (int t : hourTemps) { if (t < minH) minH = t; if (t > maxH) maxH = t; }
                                if (minH == Integer.MAX_VALUE) { minH = 0; maxH = 0; }
                                int localMin = minH - 5;
                                int localMax = maxH + 5;
                                DailyTempGraphView smallGraph = new DailyTempGraphView(getContext());
                                smallGraph.setData(hourTemps, hourLabels, localMin, localMax);
                                // density declared above
                                int heightDp = 96;
                                int graphWidth = Math.max((int)(300 * density), (int)(hourTemps.size() * 100 * density * 1.5f));

                                // build a horizontal container with fixed left/right Y label columns and a scrollable center graph
                                android.widget.LinearLayout hcontainer = new android.widget.LinearLayout(getContext());
                                hcontainer.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                                hcontainer.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(heightDp * density)));

                                int gridLines = 4;
                                // left label column
                                android.widget.LinearLayout leftCol = new android.widget.LinearLayout(getContext());
                                leftCol.setOrientation(android.widget.LinearLayout.VERTICAL);
                                leftCol.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                                leftCol.setPadding(4,0,4,(int)(24 * density));
                                leftCol.setWeightSum(gridLines + 1);
                                for (int li=0; li<=gridLines; li++){
                                    android.widget.TextView tv = new android.widget.TextView(getContext());
                                    tv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
                                    tv.setTextSize(12f);
                                    tv.setTextColor(android.graphics.Color.DKGRAY);
                                    int val = localMax - (int)(((float)li / gridLines) * (localMax - localMin));
                                    tv.setText(String.valueOf(val));
                                    tv.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.END);
                                    leftCol.addView(tv);
                                }

                                // simplified center-only scrollable bar graph for this daily card
                                android.widget.HorizontalScrollView gHsv = new android.widget.HorizontalScrollView(getContext());
                                gHsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
                                gHsv.setHorizontalScrollBarEnabled(false);
                                android.widget.LinearLayout.LayoutParams glp2 = new android.widget.LinearLayout.LayoutParams(graphWidth, (int)(heightDp * density));
                                smallGraph.setLayoutParams(glp2);
                                gHsv.addView(smallGraph);
                                android.widget.FrameLayout holder = new android.widget.FrameLayout(getContext());
                                holder.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(heightDp * density)));
                                holder.addView(gHsv);
                                byHourList.addView(holder, 0);
                            } catch (Exception ex) { /* ignore graph build errors */ }

                            byHourHeader.setOnClickListener(v -> byHourList.setVisibility(byHourList.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
                            item.addView(byHourHeader);
                            item.addView(byHourList);
                        }

                        if (dailyList != null) dailyList.addView(item, lp);

                    } catch (Exception ex) {
                        android.util.Log.d(TAG, "daily item parse failed: " + ex.getMessage());
                    }
                }
            } else {
                android.widget.TextView noData = new android.widget.TextView(getContext());
                noData.setText("No daily data");
                if (dailyList != null) dailyList.addView(noData);
            }

            // alerts/errors handled as before
            boolean hasAlerts = false; String alertsText = "";
            if (result.alerts != null && result.alerts.isJsonObject()) {
                try {
                    JsonObject root = result.alerts.getAsJsonObject();
                    JsonArray features = root.getAsJsonArray("features");
                    if (features != null && features.size() > 0) {
                        StringBuilder asb = new StringBuilder();
                        for (int i = 0; i < features.size(); i++) {
                            JsonObject feat = features.get(i).getAsJsonObject();
                            JsonObject props = feat.getAsJsonObject("properties");
                            if (props != null) {
                                if (props.has("headline")) asb.append(props.get("headline").getAsString());
                                else if (props.has("event")) asb.append(props.get("event").getAsString());
                                else asb.append("Alert");
                                asb.append('\n');
                            }
                        }
                        alertsText = asb.toString(); hasAlerts = true;
                    }
                } catch (Exception ex) { }
            }
            if (hasAlerts) {
                binding.alertsText.setVisibility(View.VISIBLE);
                binding.alertsText.setText(alertsText);
                binding.alertsText.setBackgroundColor(Color.parseColor("#FFEBEE"));
            } else { binding.alertsText.setVisibility(View.GONE); binding.alertsText.setBackground(null); }

            String errorsText = ""; if (result.errors != null && !result.errors.isEmpty()) { StringBuilder sb = new StringBuilder(); for (String e: result.errors) sb.append(e).append('\n'); errorsText = sb.toString(); }
            if (errorsText != null && !errorsText.isEmpty()) { binding.errorsText.setVisibility(View.VISIBLE); binding.errorsText.setText(errorsText); binding.errorsText.setBackgroundColor(Color.parseColor("#FFEBEE")); }
            else { binding.errorsText.setVisibility(View.GONE); binding.errorsText.setBackground(null); }

        });

        vm.getStatus().observe(getViewLifecycleOwner(), st -> {
            if (st == null) return;
            binding.progressBar.setVisibility(st.loading ? View.VISIBLE : View.GONE);
            if (st.error != null) com.google.android.material.snackbar.Snackbar.make(view, "Error: " + st.error, com.google.android.material.snackbar.Snackbar.LENGTH_LONG).show();
        });

        // Trigger example fetch for ZIP 45230
        binding.zipInput.setText("45230");
        binding.submitButton.setOnClickListener(v -> {
            String zip = binding.zipInput.getText().toString().trim();
            if (!zip.matches("\\d{5}")) {
                com.google.android.material.snackbar.Snackbar.make(view, "Please enter a valid 5-digit ZIP code", com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
                return;
            }
            vm.getWeatherByZip(zip);
        });

        // auto-fetch example ZIP on view created
        vm.getWeatherByZip("45230");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // remove sticky view if we added it to the activity root
        try {
            if (stickyTemps != null) {
                ViewGroup parent = (ViewGroup) stickyTemps.getParent();
                if (parent != null) parent.removeView(stickyTemps);
            }
        } catch (Exception ex) { }
        binding = null;
    }
}
