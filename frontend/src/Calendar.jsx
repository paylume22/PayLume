import { useState } from 'react'

const monthFormat = new Intl.DateTimeFormat(undefined, { month: 'long', year: 'numeric', timeZone: 'UTC' })
const dayFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'full', timeZone: 'UTC' })
const weekdayFormat = new Intl.DateTimeFormat(undefined, { weekday: 'short', timeZone: 'UTC' })
const weekdays = Array.from({ length: 7 }, (_, index) => weekdayFormat.format(new Date(Date.UTC(2026, 11, 7 + index))))
const utcDate = (value) => new Date(`${value}T00:00:00Z`)
const iso = (date) => date.toISOString().slice(0, 10)

export default function Calendar({ holidays, leave = [], today, canRequest = false, onRequest }) {
  const [selected, setSelected] = useState(today)
  const month = utcDate(`${selected.slice(0, 7)}-01`)
  const firstWeekday = (month.getUTCDay() + 6) % 7
  const year = month.getUTCFullYear()
  const monthIndex = month.getUTCMonth()
  const daysInMonth = new Date(Date.UTC(year, monthIndex + 1, 0)).getUTCDate()
  const days = Array.from({ length: Math.ceil((firstWeekday + daysInMonth) / 7) * 7 },
    (_, index) => new Date(Date.UTC(year, monthIndex, 1 + index - firstWeekday)))

  const events = [
    ...holidays.map((day) => ({ id: day.id, name: day.name, start: day.date, end: day.date, status: 'holiday', detail: 'Company holiday' })),
    ...leave.filter((item) => item.status !== 'REJECTED').map((item) => ({
      id: item.id, name: item.typeName, start: item.start, end: item.end, status: item.status.toLowerCase(),
      detail: `${item.status === 'APPROVED' ? 'Approved' : 'Pending'} · ${item.paid ? 'Paid' : 'Unpaid'} leave`,
    })),
  ]
  const eventsOn = (day) => events.filter(({ start, end }) => day >= start && day <= end)
  const selectedEvents = eventsOn(selected)

  function shiftMonth(offset) {
    setSelected(iso(new Date(Date.UTC(year, monthIndex + offset, 1))))
  }

  return <section className="calendar panel" aria-label="Leave and holiday calendar">
    <div className="calendar-toolbar">
      <h2 aria-live="polite">{monthFormat.format(month)}</h2>
      <div className="calendar-controls">
        <button className="secondary" onClick={() => setSelected(today)}>Today</button>
        <button className="secondary calendar-arrow" aria-label="Previous month" onClick={() => shiftMonth(-1)}>‹</button>
        <button className="secondary calendar-arrow" aria-label="Next month" onClick={() => shiftMonth(1)}>›</button>
      </div>
    </div>
    <div className="calendar-body">
      <div className="calendar-grid">
        {weekdays.map((day, index) => <span className="calendar-weekday" key={index}>{day}</span>)}
        {days.map((date) => {
          const value = iso(date)
          const dayEvents = eventsOn(value)
          const label = dayFormat.format(date)
          return <button key={value} className={`calendar-day${date.getUTCMonth() !== monthIndex ? ' outside-month' : ''}`}
            aria-label={dayEvents.length ? `${label}, ${dayEvents.length} ${dayEvents.length === 1 ? 'event' : 'events'}` : label}
            aria-current={value === today ? 'date' : undefined} aria-pressed={value === selected} onClick={() => setSelected(value)}>
            <span className="calendar-number">{date.getUTCDate()}</span>
            <span className="calendar-events" aria-hidden="true">
              {dayEvents.slice(0, 2).map((event) => <span key={event.id} className={`calendar-chip ${event.status}`}>
                <span className="calendar-event-name">{event.name}</span>
              </span>)}
              {dayEvents.length > 2 && <span className="calendar-more">+{dayEvents.length - 2}</span>}
            </span>
          </button>
        })}
      </div>
      <aside className="calendar-agenda" aria-label="Selected day">
        <h3>{dayFormat.format(utcDate(selected))}</h3>
        {selectedEvents.length ? <ul>
          {selectedEvents.map((event) => <li key={event.id}>
            <span className={`calendar-dot ${event.status}`} aria-hidden="true" />
            <div><strong>{event.name}</strong><small>{event.detail}</small></div>
          </li>)}
        </ul> : <p>No events on this day.</p>}
        {canRequest && <button className="primary" onClick={() => onRequest(selected)}>Request leave</button>}
      </aside>
    </div>
    <div className="calendar-legend">
      <span><i className="calendar-dot holiday" aria-hidden="true" /> Holiday</span>
      {canRequest && <><span><i className="calendar-dot approved" aria-hidden="true" /> Approved leave</span>
        <span><i className="calendar-dot pending" aria-hidden="true" /> Pending leave</span></>}
    </div>
  </section>
}
