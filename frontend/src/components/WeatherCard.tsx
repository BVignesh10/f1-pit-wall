import type { LiveWeather } from '../types'

interface WeatherCardProps {
  weather: LiveWeather | null
}

export function WeatherCard({ weather }: WeatherCardProps) {
  if (!weather) {
    return (
      <section className="panel">
        <div className="panel-head">
          <h2>Track conditions</h2>
        </div>
        <p className="empty">Waiting for weather data...</p>
      </section>
    )
  }

  const track = weather.trackTemperature
  const trackPercent = track == null ? 0 : Math.min(100, Math.max(0, ((track - 20) / 40) * 100))
  const wet = (weather.rainfall ?? 0) > 0

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>Track conditions</h2>
        <span className={wet ? 'pill pill-failed' : 'pill pill-finished'}>{wet ? 'WET' : 'DRY'}</span>
      </div>

      <div className="gauge-label">
        <span>Track temperature</span>
        <strong>{track != null ? `${track.toFixed(1)} °C` : '–'}</strong>
      </div>
      <div className="gauge">
        <span style={{ width: `${trackPercent}%` }} />
      </div>

      <dl className="weather-grid">
        <div>
          <dt>Air</dt>
          <dd>{weather.airTemperature != null ? `${weather.airTemperature.toFixed(1)} °C` : '–'}</dd>
        </div>
        <div>
          <dt>Humidity</dt>
          <dd>{weather.humidity != null ? `${weather.humidity.toFixed(0)} %` : '–'}</dd>
        </div>
        <div>
          <dt>Wind</dt>
          <dd>
            <span className="wind-arrow" style={{ transform: `rotate(${weather.windDirection ?? 0}deg)` }}>
              ↑
            </span>{' '}
            {weather.windSpeed != null ? `${weather.windSpeed.toFixed(1)} m/s` : '–'}
          </dd>
        </div>
        <div>
          <dt>Pressure</dt>
          <dd>{weather.pressure != null ? `${weather.pressure.toFixed(0)} hPa` : '–'}</dd>
        </div>
      </dl>
    </section>
  )
}