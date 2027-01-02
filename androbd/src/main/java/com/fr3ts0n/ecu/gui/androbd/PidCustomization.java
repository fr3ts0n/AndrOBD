package com.fr3ts0n.ecu.gui.androbd;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.fr3ts0n.ecu.EcuDataItem;
import com.fr3ts0n.ecu.EcuDataPv;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.Slider;

import java.util.List;

/**
 * Customisation of OBD data item display
 * - Allow customisation of:
 *   - Display color
 *   - Display value range (MIN/MAX)
 * - per data item
 *
 * - Store customized values to preferences
 * - Re-use preference values at further runs
 */
public class PidCustomization
    extends AppCompatActivity
{
    /** Data item to be customized */
    static EcuDataItem item;
    /**
     * Color selection
     */
    ColorAdapter colorAdapter;
    Spinner spColor;
    Integer dispColor;

    /**
     * Range selection
     */
    TextView tvMin, tvMax, tvUnits, tvUpdate;
    /** RangeSlider for customizing the display MIN/MAX range
     * @implNote
     * Since RangeSlider operates on integer-valued (float) thumbs only,
     * but final display range is defined in physical (float) values, I decided to use raw values
     * with item defined limits within the slider, but always display and return
     * physical item representation (using item specific conversion)
     */
    RangeSlider rangeSlider;
    /** Slider to set expected update period */
    Slider sliderUpdatePeriod;
    /** Display range MIN/MAX values */
    Number dispMin, dispMax;
    /** expected PID update period [ms]*/
    long updatePeriod;

    MaterialButton btnCancel, btnOk, btnReset;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.pid_customization);

        btnOk       = findViewById(R.id.btnOk);
        btnCancel   = findViewById(R.id.btnCancel);
        btnReset    = findViewById(R.id.btnReset);

        btnOk.setOnClickListener(okClicked);
        btnCancel.setOnClickListener(cancelClicked);
        btnReset.setOnClickListener(resetClicked);

        // Color selection
        colorAdapter = new ColorAdapter(this, android.R.layout.simple_spinner_dropdown_item);
        spColor = findViewById(R.id.pid_color);
        spColor.setAdapter(colorAdapter);
        spColor.setOnItemSelectedListener(colorSelected);

        // Range selection
        tvMin = findViewById(R.id.range_min);
        tvMax = findViewById(R.id.range_max);
        tvUnits = findViewById(R.id.range_units);
        rangeSlider = findViewById(R.id.range_slider);
        rangeSlider.addOnChangeListener(rangeChanged);

        tvUpdate = findViewById(R.id.txt_update_period);
        sliderUpdatePeriod = findViewById(R.id.slider_update_period);
        sliderUpdatePeriod.addOnChangeListener(updatePeriodChanged);
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        TextView tv = findViewById(R.id.data_item);
        tv.setText((String)item.pv.get(EcuDataPv.FID_DESCRIPT));

        // Color selection
        Integer color = ColorAdapter.getItemColor(item.pv);
        int pos = colorAdapter.getPosition(color);
        spColor.setSelection(pos);

        // Display range
        TextView tvUnits = findViewById(R.id.range_units);
        tvUnits.setText((String)item.pv.get(EcuDataPv.FID_UNITS));

        float minValue = item.rawMin();
        float maxValue = item.rawMax();
        // RangeSlider requires valueFrom < valueTo strictly; guard the (unlikely) degenerate
        // zero-width-item case that the previous SeekBar-based UI tolerated silently.
        if (maxValue <= minValue) maxValue = minValue + 1;
        rangeSlider.setValueFrom(minValue);
        rangeSlider.setValueTo(maxValue);

        // Indicate current display range
        dispMin = (Number) item.pv.get(EcuDataPv.FID_MIN);
        if(dispMin == null) dispMin = item.physMin();

        dispMax = (Number) item.pv.get(EcuDataPv.FID_MAX);
        if(dispMax == null) dispMax = item.physMax();

        // Clamp to the slider's configured bounds: a stored preference can fall outside the
        // item's current range if the item definition changed since it was saved, and unlike
        // the previous SeekBar (which silently clamped), RangeSlider throws on out-of-bounds
        // values.
        float rawDispMin = clamp((float) item.rawVal(dispMin), minValue, maxValue);
        float rawDispMax = clamp((float) item.rawVal(dispMax), minValue, maxValue);
        rangeSlider.setValues(Math.min(rawDispMin, rawDispMax), Math.max(rawDispMin, rawDispMax));

        updatePeriod = item.updatePeriod_ms;
        // Same guard as above: a stored period beyond the slider's limits would throw
        sliderUpdatePeriod.setValue(clamp((float)(updatePeriod / 1000),
                                          sliderUpdatePeriod.getValueFrom(),
                                          sliderUpdatePeriod.getValueTo()));
    }

    /**
     * Listener for Color selection
     */
    AdapterView.OnItemSelectedListener colorSelected = new AdapterView.OnItemSelectedListener()
    {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id)
        {
            dispColor = colorAdapter.getItem(position);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent)
        {

        }
    };

    /**
     * OK Button handler
     */
    View.OnClickListener okClicked = new View.OnClickListener()
    {

        @Override
        public void onClick(View v)
        {
            SharedPreferences.Editor ed = MainActivity.prefs.edit();

            String mnemonic = (String)item.pv.get(EcuDataPv.FID_MNEMONIC);
            // Save Color selection
            String prefName = mnemonic.concat("/").concat(EcuDataPv.FID_COLOR);
            ed.putInt(prefName, dispColor);

            // Save range selection
            prefName = mnemonic.concat("/").concat(EcuDataPv.FID_MIN);
            ed.putFloat(prefName, dispMin.floatValue());
            prefName = mnemonic.concat("/").concat(EcuDataPv.FID_MAX);
            ed.putFloat(prefName, dispMax.floatValue());

            prefName = mnemonic.concat("/").concat(EcuDataPv.FID_UPDT_PERIOD);
            ed.putLong(prefName, updatePeriod);

            ed.apply();

            finish();
        }
    };

    /**
     * CANCEL Button handler
     */
    View.OnClickListener cancelClicked = new View.OnClickListener()
    {

        @Override
        public void onClick(View v)
        {
            finish();
        }
    };

    /**
     * RESET Button handler
     */
    View.OnClickListener resetClicked = new View.OnClickListener()
    {

        @Override
        public void onClick(View v)
        {
            SharedPreferences.Editor ed = MainActivity.prefs.edit();

            String mnemonic = (String)item.pv.get(EcuDataPv.FID_MNEMONIC);
            // Reset Color selection
            String prefName = mnemonic.concat("/").concat(EcuDataPv.FID_COLOR);
            ed.remove(prefName);
            item.pv.remove(EcuDataPv.FID_COLOR);

            // Reset range selection
            prefName = mnemonic.concat("/").concat(EcuDataPv.FID_MIN);
            ed.remove(prefName);
            item.pv.remove(EcuDataPv.FID_MIN);

            prefName = mnemonic.concat("/").concat(EcuDataPv.FID_MAX);
            ed.remove(prefName);
            item.pv.remove(EcuDataPv.FID_MAX);

            ed.apply();

            finish();
        }
    };

    /**
     * Listener for display range (RangeSlider) changes
     */
    RangeSlider.OnChangeListener rangeChanged = new RangeSlider.OnChangeListener()
    {
        @Override
        public void onValueChange(RangeSlider slider, float value, boolean fromUser)
        {
            try
            {
                String format = (String) item.pv.get(EcuDataPv.FID_FORMAT);
                List<Float> values = slider.getValues();
                dispMin = item.physVal((long)(float) values.get(0));
                dispMax = item.physVal((long)(float) values.get(1));
                tvMin.setText(String.format(format, dispMin));
                tvMax.setText(String.format(format, dispMax));
            }
            catch(Exception ex)
            {
                // ignore
            }
        }
    };

    /**
     * Listener for update period Slider changes
     */
    Slider.OnChangeListener updatePeriodChanged = new Slider.OnChangeListener()
    {
        @Override
        public void onValueChange(Slider slider, float value, boolean fromUser)
        {
            updatePeriod = (long)(value * 1000);
            tvUpdate.setText(String.valueOf((int) value));
        }
    };

    /**
     * Clamp a value to the inclusive range [min, max]
     */
    private static float clamp(float value, float min, float max)
    {
        return Math.max(min, Math.min(max, value));
    }
}