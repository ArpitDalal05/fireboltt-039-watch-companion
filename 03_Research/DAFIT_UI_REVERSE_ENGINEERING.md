# Da Fit UI Reverse Engineering (`DAFIT_UI_REVERSE_ENGINEERING.md`)

**Reference:** `D:\SmartwatchProject\03_try\resources\res\layout\` & `values\colors.xml` (`com.crrepa.band.dafit`)

---

## 1. Navigation & Screen Structure
- **`activity_main.xml`:** `NoScrollViewPager` (`vp_content`) above a `1dp` `BorderView` divider and white `TabLayout` (`tl_tab`).
- **`fragment_band_today_data.xml` (Today Dashboard):**
  - White `#FFFFFF` background, `20dp` horizontal padding.
  - Top date caption (`12sp`, muted), large bold `"Today"` (`32sp`, `#000000`), status/weather sub-line (`12sp`).
  - Vertical `RecyclerView` (`rcv_band_data`) of rounded metric cards (`#F7F7F7` / `#FFFFFF`).
- **`fragment_band_setting.xml` (Device Screen):**
  - `NestedScrollView` containing `rcv_band_setting_list` (device status header + settings list).

## 2. Extracted Color Palette (`colors.xml`)
- **Background:** `#FFFFFF` (`bg_1_ff`)
- **Card Surface:** `#F7F7F7` (`bg_2_f7`, `assist_2`)
- **Divider:** `#EDEDED` (`assist_4`)
- **Primary Text:** `#222222` (`assist_13`)
- **Secondary / Muted Text:** `#666666` (`assist_11`), `#999999` (`assist_10`)
- **Activity Orange:** `#FA8749` (`analysis_bg_2_nav`)
- **Heart Rate / Alert Coral:** `#FF525C` (`assist_15`)
- **Battery / SpO2 Green:** `#20D98C` (`bo_10`)
