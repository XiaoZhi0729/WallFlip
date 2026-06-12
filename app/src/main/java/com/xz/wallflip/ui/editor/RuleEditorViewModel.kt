package com.xz.wallflip.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xz.wallflip.data.model.TriggerCondition
import com.xz.wallflip.data.model.WallpaperMode
import com.xz.wallflip.data.model.WallpaperRule
import com.xz.wallflip.data.model.WallpaperSource
import com.xz.wallflip.data.repository.RuleRepository
import com.xz.wallflip.domain.scheduler.WallpaperScheduler
import com.xz.wallflip.domain.sunrisesunset.SunriseSunsetRepository
import com.xz.wallflip.util.LocationHelper
import com.xz.wallflip.util.LocationSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class SunriseSunsetPreview(
    val sunrise: LocalTime?,
    val sunset: LocalTime?,
    val locationSource: LocationSource
)

class RuleEditorViewModel(
    private val repository: RuleRepository,
    private val scheduler: WallpaperScheduler,
    val ruleId: Long?
) : ViewModel() {
    private val locationHelper = LocationHelper(scheduler.context)
    private val sunriseSunsetRepo = SunriseSunsetRepository(scheduler.context)

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _triggerType = MutableStateFlow(TriggerType.SYSTEM_THEME)
    val triggerType: StateFlow<TriggerType> = _triggerType.asStateFlow()

    private val _fixedStartTime = MutableStateFlow(LocalTime.of(8, 0))
    val fixedStartTime: StateFlow<LocalTime> = _fixedStartTime.asStateFlow()

    private val _fixedEndTime = MutableStateFlow(LocalTime.of(18, 0))
    val fixedEndTime: StateFlow<LocalTime> = _fixedEndTime.asStateFlow()

    // 日出日落相关状态
    private val _sunriseOffset = MutableStateFlow(0)
    val sunriseOffset: StateFlow<Int> = _sunriseOffset.asStateFlow()

    private val _sunsetOffset = MutableStateFlow(0)
    val sunsetOffset: StateFlow<Int> = _sunsetOffset.asStateFlow()

    private val _latitude = MutableStateFlow<Double?>(null)
    val latitude: StateFlow<Double?> = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow<Double?>(null)
    val longitude: StateFlow<Double?> = _longitude.asStateFlow()

    private val _todayPreview = MutableStateFlow<SunriseSunsetPreview?>(null)
    val todayPreview: StateFlow<SunriseSunsetPreview?> = _todayPreview.asStateFlow()

    private val _locationSource = MutableStateFlow<LocationSource>(LocationSource.TIMEZONE)
    val locationSource: StateFlow<LocationSource> = _locationSource.asStateFlow()

    private val _dayLockWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val dayLockWallpaper: StateFlow<WallpaperSource?> = _dayLockWallpaper.asStateFlow()

    private val _dayDesktopWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val dayDesktopWallpaper: StateFlow<WallpaperSource?> = _dayDesktopWallpaper.asStateFlow()

    private val _nightLockWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val nightLockWallpaper: StateFlow<WallpaperSource?> = _nightLockWallpaper.asStateFlow()

    private val _nightDesktopWallpaper = MutableStateFlow<WallpaperSource?>(null)
    val nightDesktopWallpaper: StateFlow<WallpaperSource?> = _nightDesktopWallpaper.asStateFlow()

    private var loadedDayLockWallpaper: WallpaperSource? = null
    private var loadedDayDesktopWallpaper: WallpaperSource? = null
    private var loadedNightLockWallpaper: WallpaperSource? = null
    private var loadedNightDesktopWallpaper: WallpaperSource? = null
    private var loadedName: String = ""
    private var loadedTriggerType: TriggerType = TriggerType.SYSTEM_THEME
    private var loadedFixedStartTime: LocalTime = LocalTime.of(8, 0)
    private var loadedFixedEndTime: LocalTime = LocalTime.of(18, 0)
    private var loadedSunriseOffset: Int = 0
    private var loadedSunsetOffset: Int = 0

    private val _dayTopIsLock = MutableStateFlow(true)
    val dayTopIsLock: StateFlow<Boolean> = _dayTopIsLock.asStateFlow()

    private val _nightTopIsLock = MutableStateFlow(true)
    val nightTopIsLock: StateFlow<Boolean> = _nightTopIsLock.asStateFlow()

    private val _lockScreenChangeEnabled = MutableStateFlow(false)
    val lockScreenChangeEnabled: StateFlow<Boolean> = _lockScreenChangeEnabled.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    init {
        if (ruleId != null) {
            loadRule(ruleId)
        }
    }

    private fun loadRule(id: Long) {
        viewModelScope.launch {
            repository.getRuleById(id)?.let { rule ->
                _name.value = rule.name
                loadedName = rule.name
                _dayLockWallpaper.value = rule.dayLockWallpaper
                _dayDesktopWallpaper.value = rule.dayDesktopWallpaper
                _nightLockWallpaper.value = rule.nightLockWallpaper
                _nightDesktopWallpaper.value = rule.nightDesktopWallpaper
                loadedDayLockWallpaper = rule.dayLockWallpaper
                loadedDayDesktopWallpaper = rule.dayDesktopWallpaper
                loadedNightLockWallpaper = rule.nightLockWallpaper
                loadedNightDesktopWallpaper = rule.nightDesktopWallpaper
                _lockScreenChangeEnabled.value = rule.lockScreenChangeEnabled

                when (val trigger = rule.trigger) {
                    is TriggerCondition.FixedTime -> {
                        _triggerType.value = TriggerType.FIXED_TIME
                        loadedTriggerType = TriggerType.FIXED_TIME
                        _fixedStartTime.value = trigger.startTime
                        loadedFixedStartTime = trigger.startTime
                        _fixedEndTime.value = trigger.endTime
                        loadedFixedEndTime = trigger.endTime
                    }
                    TriggerCondition.SystemThemeMode -> {
                        _triggerType.value = TriggerType.SYSTEM_THEME
                        loadedTriggerType = TriggerType.SYSTEM_THEME
                    }
                    is TriggerCondition.SunriseSunset -> {
                        _triggerType.value = TriggerType.SUNRISE_SUNSET
                        loadedTriggerType = TriggerType.SUNRISE_SUNSET
                        _sunriseOffset.value = trigger.sunriseOffsetMinutes
                        loadedSunriseOffset = trigger.sunriseOffsetMinutes
                        _sunsetOffset.value = trigger.sunsetOffsetMinutes
                        loadedSunsetOffset = trigger.sunsetOffsetMinutes
                        _latitude.value = trigger.latitude
                        _longitude.value = trigger.longitude
                        updateTodayPreview()
                    }
                }
            }
        }
    }

    fun updateName(newName: String) { _name.value = newName }
    fun updateTriggerType(type: TriggerType) {
        _triggerType.value = type
        if (type == TriggerType.SUNRISE_SUNSET) updateTodayPreview()
    }
    fun updateFixedStartTime(time: LocalTime) { _fixedStartTime.value = time }
    fun updateFixedEndTime(time: LocalTime) { _fixedEndTime.value = time }
    fun updateDayTopIsLock(topIsLock: Boolean) { _dayTopIsLock.value = topIsLock }
    fun updateNightTopIsLock(topIsLock: Boolean) { _nightTopIsLock.value = topIsLock }
    fun updateLockScreenChangeEnabled(enabled: Boolean) { _lockScreenChangeEnabled.value = enabled }
    fun clearSaveError() { _saveError.value = null }

    fun hasChanges(): Boolean {
        return _name.value != loadedName ||
            _triggerType.value != loadedTriggerType ||
            _fixedStartTime.value != loadedFixedStartTime ||
            _fixedEndTime.value != loadedFixedEndTime ||
            _sunriseOffset.value != loadedSunriseOffset ||
            _sunsetOffset.value != loadedSunsetOffset ||
            _dayLockWallpaper.value != loadedDayLockWallpaper ||
            _dayDesktopWallpaper.value != loadedDayDesktopWallpaper ||
            _nightLockWallpaper.value != loadedNightLockWallpaper ||
            _nightDesktopWallpaper.value != loadedNightDesktopWallpaper
    }

    fun updateSunriseOffset(offsetMinutes: Int) {
        _sunriseOffset.value = offsetMinutes
        updateTodayPreview()
    }

    fun updateSunsetOffset(offsetMinutes: Int) {
        _sunsetOffset.value = offsetMinutes
        updateTodayPreview()
    }

    fun updateLocation(lat: Double?, lng: Double?) {
        _latitude.value = lat
        _longitude.value = lng
        updateTodayPreview()
    }

    /**
     * 请求获取 GPS 位置并刷新预览。
     */
    fun requestGpsLocation() {
        val resolved = locationHelper.resolveLocation(null, null)
        _latitude.value = resolved.latitude
        _longitude.value = resolved.longitude
        _locationSource.value = resolved.source
        updateTodayPreview()
    }

    /**
     * 计算今日日出日落预览。
     */
    private fun updateTodayPreview() {
        val resolved = locationHelper.resolveLocation(_latitude.value, _longitude.value)
        viewModelScope.launch {
            val result = sunriseSunsetRepo.getSunriseSunset(
                date = LocalDate.now(),
                manualLat = _latitude.value,
                manualLng = _longitude.value,
                zoneId = ZoneId.systemDefault()
            )
            _todayPreview.value = SunriseSunsetPreview(
                sunrise = result.sunrise?.plusMinutes(_sunriseOffset.value.toLong()),
                sunset = result.sunset?.plusMinutes(_sunsetOffset.value.toLong()),
                locationSource = resolved.source
            )
            _locationSource.value = resolved.source
        }
    }

    fun updateDayLockWallpaper(source: WallpaperSource) { _dayLockWallpaper.value = source }
    fun updateDayDesktopWallpaper(source: WallpaperSource) { _dayDesktopWallpaper.value = source }
    fun updateNightLockWallpaper(source: WallpaperSource) { _nightLockWallpaper.value = source }
    fun updateNightDesktopWallpaper(source: WallpaperSource) { _nightDesktopWallpaper.value = source }

    fun getLockWallpaper(mode: WallpaperMode): WallpaperSource? {
        return when (mode) {
            WallpaperMode.DAY -> _dayLockWallpaper.value
            WallpaperMode.NIGHT -> _nightLockWallpaper.value
        }
    }

    fun getDesktopWallpaper(mode: WallpaperMode): WallpaperSource? {
        return when (mode) {
            WallpaperMode.DAY -> _dayDesktopWallpaper.value
            WallpaperMode.NIGHT -> _nightDesktopWallpaper.value
        }
    }

    fun syncSavedWallpapers(
        dayLock: WallpaperSource,
        dayDesktop: WallpaperSource?,
        nightLock: WallpaperSource?,
        nightDesktop: WallpaperSource?
    ) {
        _dayLockWallpaper.value = dayLock
        _dayDesktopWallpaper.value = dayDesktop
        _nightLockWallpaper.value = nightLock
        _nightDesktopWallpaper.value = nightDesktop
        loadedDayLockWallpaper = dayLock
        loadedDayDesktopWallpaper = dayDesktop
        loadedNightLockWallpaper = nightLock
        loadedNightDesktopWallpaper = nightDesktop
    }

    private fun resolveWallpaperForSave(
        current: WallpaperSource?,
        loaded: WallpaperSource?,
        latest: WallpaperSource?
    ): WallpaperSource? {
        return if (current != loaded) current ?: latest else latest
    }

    fun saveRule(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val trigger = when (_triggerType.value) {
                TriggerType.FIXED_TIME -> TriggerCondition.FixedTime(_fixedStartTime.value, _fixedEndTime.value)
                TriggerType.SYSTEM_THEME -> TriggerCondition.SystemThemeMode
                TriggerType.SUNRISE_SUNSET -> TriggerCondition.SunriseSunset(
                    sunriseOffsetMinutes = _sunriseOffset.value,
                    sunsetOffsetMinutes = _sunsetOffset.value,
                    latitude = _latitude.value,
                    longitude = _longitude.value
                )
            }

            if (ruleId == null) {
                val dayLock = _dayLockWallpaper.value
                if (dayLock == null) {
                    _saveError.value = "请选择浅色锁屏壁纸"
                    return@launch
                }

                val rule = WallpaperRule(
                    id = 0,
                    name = _name.value.ifBlank { "未命名规则" },
                    enabled = false,
                    trigger = trigger,
                    dayLockWallpaper = dayLock,
                    dayDesktopWallpaper = _dayDesktopWallpaper.value,
                    nightLockWallpaper = _nightLockWallpaper.value,
                    nightDesktopWallpaper = _nightDesktopWallpaper.value,
                    lockScreenChangeEnabled = _lockScreenChangeEnabled.value
                )

                repository.insertRule(rule)
                onSuccess()
                return@launch
            }

            val existingRule = repository.getRuleById(ruleId)
            if (existingRule == null) {
                _saveError.value = "规则已被删除"
                return@launch
            }

            val dayLock = resolveWallpaperForSave(_dayLockWallpaper.value, loadedDayLockWallpaper, existingRule.dayLockWallpaper)
                ?: existingRule.dayLockWallpaper
            val dayDesktop = resolveWallpaperForSave(_dayDesktopWallpaper.value, loadedDayDesktopWallpaper, existingRule.dayDesktopWallpaper)
            val nightLock = resolveWallpaperForSave(_nightLockWallpaper.value, loadedNightLockWallpaper, existingRule.nightLockWallpaper)
            val nightDesktop = resolveWallpaperForSave(_nightDesktopWallpaper.value, loadedNightDesktopWallpaper, existingRule.nightDesktopWallpaper)

            val rule = existingRule.copy(
                name = _name.value.ifBlank { "未命名规则" },
                trigger = trigger,
                dayLockWallpaper = dayLock,
                dayDesktopWallpaper = dayDesktop,
                nightLockWallpaper = nightLock,
                nightDesktopWallpaper = nightDesktop,
                lockScreenChangeEnabled = _lockScreenChangeEnabled.value
            )

            repository.updateRule(rule)

            _dayLockWallpaper.value = dayLock
            _dayDesktopWallpaper.value = dayDesktop
            _nightLockWallpaper.value = nightLock
            _nightDesktopWallpaper.value = nightDesktop
            loadedDayLockWallpaper = dayLock
            loadedDayDesktopWallpaper = dayDesktop
            loadedNightLockWallpaper = nightLock
            loadedNightDesktopWallpaper = nightDesktop
            loadedName = rule.name
            loadedTriggerType = _triggerType.value
            loadedFixedStartTime = _fixedStartTime.value
            loadedFixedEndTime = _fixedEndTime.value
            loadedSunriseOffset = _sunriseOffset.value
            loadedSunsetOffset = _sunsetOffset.value

            if (rule.enabled) {
                scheduler.scheduleRule(rule, applyImmediately = true)
            }

            onSuccess()
        }
    }
}

enum class TriggerType {
    SYSTEM_THEME,
    FIXED_TIME,
    SUNRISE_SUNSET
}
