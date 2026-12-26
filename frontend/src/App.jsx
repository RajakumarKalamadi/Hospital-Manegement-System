import { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'

const dateText = (value) => value ? new Date(value).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' }) : '—'
const shortDate = (value) => value ? new Date(`${value}T00:00:00`).toLocaleDateString(undefined, { dateStyle: 'medium' }) : '—'

function App() {
  const [user, setUser] = useState(null)
  const [sessionLoading, setSessionLoading] = useState(Boolean(localStorage.getItem('medicare-token')))
  const [authMode, setAuthMode] = useState('login')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [bookingMessage, setBookingMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const [profile, setProfile] = useState(null)
  const [dashboard, setDashboard] = useState(null)
  const [doctors, setDoctors] = useState([])
  const [departments, setDepartments] = useState([])
  const [departmentChoice, setDepartmentChoice] = useState('new')
  const [appointments, setAppointments] = useState([])
  const [notifications, setNotifications] = useState([])
  const [users, setUsers] = useState([])
  const [consultations, setConsultations] = useState([])
  const [prescriptions, setPrescriptions] = useState([])
  const [invoices, setInvoices] = useState([])
  const [consultationFor, setConsultationFor] = useState(null)
  const [doctorFormOpen, setDoctorFormOpen] = useState(false)
  const [profileMenuOpen, setProfileMenuOpen] = useState(false)
  const [accountPanel, setAccountPanel] = useState('')

  const loadWorkspace = useCallback(async (account) => {
    setError('')
    const role = account.role?.toUpperCase()
    try {
      if (role === 'ADMIN') {
        const [result, userList, departmentList] = await Promise.all([
          api('/dashboard/admin'), api('/users'), api('/departments'),
        ])
        setDashboard(result)
        setUsers(userList)
        setDepartments(departmentList)
        setDepartmentChoice(departmentList.length ? String(departmentList[0].id) : 'new')
        setInvoices(await api('/billing/invoices'))
      } else if (role === 'PATIENT') {
        const patient = await api(`/patients/user/${account.id}`)
        setProfile(patient)
        const [summary, list, history, bills, prescriptionsList] = await Promise.all([
          api(`/dashboard/patient/${patient.id}`),
          api(`/appointments/patient/${patient.id}`),
          api(`/consultations/patient/${patient.id}`),
          api(`/billing/patient/${patient.id}`),
          api(`/consultations/patient/${patient.id}/prescriptions`),
        ])
        setDashboard(summary)
        setAppointments(list)
        setConsultations(history)
        setInvoices(bills)
        setPrescriptions(prescriptionsList)
      } else if (role === 'DOCTOR') {
        const doctor = await api(`/doctors/user/${account.id}`)
        setProfile(doctor)
        const [summary, list, history] = await Promise.all([
          api(`/dashboard/doctor/${doctor.id}`),
          api(`/appointments/doctor/${doctor.id}`),
          api(`/consultations/doctor/${doctor.id}`),
        ])
        setDashboard(summary)
        setAppointments(list)
        setConsultations(history)
      }
      const feed = await api('/notifications').catch(() => [])
      setNotifications(feed)
    } catch (loadError) {
      setError(loadError.message)
    }
  }, [])

  useEffect(() => {
    if (!localStorage.getItem('medicare-token')) return
    api('/users/me').then(async (account) => {
      setUser(account)
      await loadWorkspace(account)
    }).catch((loadError) => {
      localStorage.removeItem('medicare-token')
      setError(loadError.message)
    }).finally(() => setSessionLoading(false))
  }, [loadWorkspace])

  useEffect(() => {
    api('/doctors').then(setDoctors).catch(() => setDoctors([]))
  }, [])

  async function authenticate(event) {
    event.preventDefault()
    setBusy(true); setError(''); setNotice('')
    const data = new FormData(event.currentTarget)
    const payload = Object.fromEntries(data.entries())
    try {
      const result = await api(`/auth/${authMode === 'login' ? 'login' : 'register'}`, {
        method: 'POST', body: JSON.stringify(payload),
      })
      localStorage.setItem('medicare-token', result.accessToken)
      setUser(result.user)
      await loadWorkspace(result.user)
    } catch (requestError) { setError(requestError.message) }
    finally { setBusy(false) }
  }

  async function book(event) {
    event.preventDefault(); setBusy(true); setError(''); setNotice(''); setBookingMessage('')
    const form = event.currentTarget
    const data = new FormData(event.currentTarget)
    const payload = Object.fromEntries(data.entries())
    try {
      await api('/appointments', { method: 'POST', body: JSON.stringify({
        patientId: profile.id,
        doctorId: Number(payload.doctorId),
        appointmentDateTime: payload.appointmentDateTime,
        reason: payload.reason,
      }) })
      setNotice('Appointment request sent. You’ll see it here once it is saved.')
      setBookingMessage('Appointment request sent. It should now appear as pending in your appointments.')
      form.reset()
      await loadWorkspace(user)
    } catch (requestError) { setError(requestError.message); setBookingMessage(`Booking failed: ${requestError.message}`) }
    finally { setBusy(false) }
  }

  async function setAppointmentStatus(appointmentId, status) {
    setError('')
    try {
      await api(`/appointments/${appointmentId}/status`, {
        method: 'PUT', body: JSON.stringify({ status }),
      })
      await loadWorkspace(user)
    } catch (requestError) { setError(requestError.message) }
  }

  async function markNotification(id) {
    try {
      await api(`/notifications/${id}/read`, { method: 'PUT' })
      setNotifications((items) => items.map((item) => item.id === id ? { ...item, read: true } : item))
    } catch (requestError) { setError(requestError.message) }
  }

  async function cancelAppointment(appointmentId) {
    setError('')
    try {
      await api(`/appointments/${appointmentId}/cancel`, { method: 'PUT' })
      await loadWorkspace(user)
    } catch (requestError) { setError(requestError.message) }
  }

  async function toggleUser(userId, active) {
    setError('')
    try {
      await api(`/users/${userId}/status`, {
        method: 'PUT', body: JSON.stringify({ active: !active }),
      })
      setUsers((items) => items.map((item) => item.id === userId ? { ...item, active: !active } : item))
    } catch (requestError) { setError(requestError.message) }
  }

  async function deleteUser(userId, name) {
    if (!window.confirm(`Permanently delete ${name}'s account? Accounts with appointment history cannot be deleted.`)) return
    setError(''); setNotice('')
    try {
      await api(`/users/${userId}`, { method: 'DELETE' })
      setUsers((items) => items.filter((item) => item.id !== userId))
      setNotice(`${name}'s account was deleted.`)
    } catch (requestError) { setError(requestError.message) }
  }

  async function changePassword(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    try {
      await api('/users/me/password', { method: 'PUT', body: JSON.stringify({ currentPassword: data.get('currentPassword'), newPassword: data.get('newPassword') }) })
      setNotice('Password updated successfully.')
      setAccountPanel('')
    } catch (requestError) { setError(requestError.message) }
  }

  async function updatePatientProfile(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    try {
      await api(`/patients/${profile.id}`, { method: 'PUT', body: JSON.stringify({ dateOfBirth: data.get('dateOfBirth') || null, gender: data.get('gender'), bloodGroup: data.get('bloodGroup'), phone: data.get('phone'), address: data.get('address') }) })
      setProfile((current) => ({ ...current, dateOfBirth: data.get('dateOfBirth') || null, gender: data.get('gender'), bloodGroup: data.get('bloodGroup'), phone: data.get('phone'), address: data.get('address') }))
      setNotice('Profile updated.')
      setAccountPanel('')
    } catch (requestError) { setError(requestError.message) }
  }

  async function updateDoctorProfile(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    try {
      const updated = await api(`/doctors/${profile.id}`, { method: 'PUT', body: JSON.stringify({
        userId: profile.userId, departmentId: profile.departmentId,
        specialization: data.get('specialization'), qualification: data.get('qualification'),
        experienceYears: Number(data.get('experienceYears')), bio: data.get('bio'),
        consultationFee: Number(data.get('consultationFee')), joiningDate: profile.joiningDate,
      }) })
      setProfile(updated); setDoctors((items) => items.map((item) => item.id === updated.id ? updated : item))
      setNotice('Profile updated.'); setAccountPanel('')
    } catch (requestError) { setError(requestError.message) }
  }

  async function recordPayment(invoiceId) {
    const method = window.prompt('Enter the payment method (cash, card, UPI, etc.):')
    if (!method?.trim()) return
    try {
      await api(`/billing/invoices/${invoiceId}/payments`, {
        method: 'POST', body: JSON.stringify({ method: method.trim() }),
      })
      setInvoices((items) => items.map((item) => item.id === invoiceId ? { ...item, status: 'PAID' } : item))
    } catch (requestError) { setError(requestError.message) }
  }

  async function deactivateAccount() {
    if (!window.confirm('Deactivate your account? Your appointments and records will be kept, and you will be signed out.')) return
    try {
      await api('/users/me/deactivate', { method: 'PUT' })
      signOut()
    } catch (requestError) { setError(requestError.message) }
  }

  async function deleteAccount() {
    if (!window.confirm('Permanently delete your account? This cannot be undone. Accounts with appointment history cannot be deleted.')) return
    try {
      await api('/users/me', { method: 'DELETE' })
      signOut()
    } catch (requestError) { setError(requestError.message) }
  }

  async function saveConsultation(event) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    setError('')
    try {
      await api('/consultations', { method: 'POST', body: JSON.stringify({
        appointmentId: consultationFor,
        diagnosis: data.get('diagnosis'),
        notes: data.get('notes'),
      }) })
      setConsultationFor(null)
      form.reset()
      await loadWorkspace(user)
      setNotice('Consultation record saved.')
    } catch (requestError) { setError(requestError.message) }
  }

  async function addDoctor(event) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    setBusy(true); setError(''); setNotice('')
    try {
      const created = await api('/doctors/onboard', { method: 'POST', body: JSON.stringify({
        fullName: data.get('fullName'),
        email: data.get('email'),
        password: data.get('password'),
        departmentId: data.get('departmentId') === 'new' ? null : Number(data.get('departmentId')),
        departmentName: data.get('departmentName'),
        specialization: data.get('specialization'),
        qualification: data.get('qualification'),
        experienceYears: Number(data.get('experienceYears')),
        bio: data.get('bio'),
        consultationFee: Number(data.get('consultationFee')),
        joiningDate: data.get('joiningDate') || null,
        availableDays: data.getAll('availableDays'),
        startTime: data.get('startTime'),
        endTime: data.get('endTime'),
        appointmentDurationMinutes: Number(data.get('appointmentDurationMinutes')),
      }) })
      form.reset()
      setDoctorFormOpen(false)
      await loadWorkspace(user)
      setDoctors((items) => [...items, created])
      setNotice(`Doctor account created for ${created.fullName}. They can now sign in with the email and password you set.`)
    } catch (requestError) { setError(requestError.message) }
    finally { setBusy(false) }
  }

  function signOut() {
    localStorage.removeItem('medicare-token')
    setUser(null); setProfile(null); setDashboard(null); setAppointments([]); setNotifications([])
    setNotice(''); setError('')
  }

  if (sessionLoading) return <div className="center-screen"><div className="loader" /><span>Opening your care portal…</span></div>
  if (!user) return <AuthScreen mode={authMode} setMode={setAuthMode} onSubmit={authenticate} busy={busy} error={error} doctors={doctors} />

  const role = user.role?.toUpperCase()
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#home"><span className="brand-mark">✚</span><span>MediCare<small>CARE, CONNECTED</small></span></a>
        <div className="nav-label">WORKSPACE</div>
        <a className="nav-item active" href="#overview"><span>▦</span> Overview</a>
        {role === 'PATIENT' && <a className="nav-item" href="#book"><span>＋</span> Book a visit</a>}
        {role !== 'ADMIN' && <a className="nav-item" href="#appointments"><span>▤</span> Appointments</a>}
        <a className="nav-item" href="#notifications"><span>♧</span> Notifications <i>{notifications.filter((item) => !item.read).length}</i></a>
        <div className="sidebar-bottom"><div className="avatar">{user.fullName?.slice(0, 1).toUpperCase()}</div><div className="sidebar-user"><b>{user.fullName}</b><small>{role?.toLowerCase()}</small></div><button className="icon-button" title="Sign out" onClick={signOut}>↗</button></div>
      </aside>
      <main className="main-area">
        <header className="topbar"><div><span className="eyebrow">MEDICARE PORTAL</span><h1 id="overview">Good day, {user.fullName?.split(' ')[0]}</h1></div><div className="topbar-right"><span className="secure-pill"><span /> Secure session</span><div className="profile-menu-wrap"><button className="avatar small-avatar" onClick={() => setProfileMenuOpen((open) => !open)} title="Account options" aria-expanded={profileMenuOpen}>{user.fullName?.slice(0, 1).toUpperCase()}</button>{profileMenuOpen && <div className="profile-menu">{role !== 'ADMIN' && <button onClick={() => { setAccountPanel('profile'); setProfileMenuOpen(false) }}>Edit profile</button>}<button onClick={() => { setAccountPanel('password'); setProfileMenuOpen(false) }}>Change password</button><button onClick={signOut}>Logout</button></div>}</div></div></header>
        {error && <div className="alert error">{error}<button onClick={() => setError('')}>×</button></div>}
        {notice && <div className="alert success">{notice}<button onClick={() => setNotice('')}>×</button></div>}
        {accountPanel === 'password' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">ACCOUNT</span><h2>Change password</h2></div><button className="subtle-action" onClick={() => setAccountPanel('')}>Close</button></div><form className="booking-form" onSubmit={changePassword}><label>Current password<input name="currentPassword" type="password" required /></label><label>New password<input name="newPassword" type="password" minLength="8" maxLength="72" required /></label><button className="primary-button">Update password</button></form></section>}
        {accountPanel === 'profile' && role === 'PATIENT' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">PROFILE</span><h2>Edit patient profile</h2></div><button className="subtle-action" onClick={() => setAccountPanel('')}>Close</button></div><form className="booking-form" onSubmit={updatePatientProfile}><label>Date of birth<input name="dateOfBirth" type="date" defaultValue={profile?.dateOfBirth || ''} /></label><label>Gender<input name="gender" maxLength="15" defaultValue={profile?.gender || ''} /></label><label>Blood group<input name="bloodGroup" maxLength="20" defaultValue={profile?.bloodGroup || ''} /></label><label>Phone<input name="phone" maxLength="20" defaultValue={profile?.phone || ''} /></label><label className="wide-field">Address<input name="address" maxLength="500" defaultValue={profile?.address || ''} /></label><button className="primary-button">Save profile</button></form></section>}
        {accountPanel === 'profile' && role === 'DOCTOR' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">PROFILE</span><h2>Edit doctor profile</h2></div><button className="subtle-action" onClick={() => setAccountPanel('')}>Close</button></div><form className="booking-form" onSubmit={updateDoctorProfile}><label>Specialization<input name="specialization" required maxLength="150" defaultValue={profile?.specialization || ''} /></label><label>Qualification<input name="qualification" maxLength="100" defaultValue={profile?.qualification || ''} /></label><label>Experience (years)<input name="experienceYears" type="number" min="0" required defaultValue={profile?.experienceYears ?? 0} /></label><label>Consultation fee<input name="consultationFee" type="number" min="0" step="0.01" required defaultValue={profile?.consultationFee ?? 0} /></label><label className="wide-field">Bio<textarea name="bio" rows="3" maxLength="1000" defaultValue={profile?.bio || ''} /></label><button className="primary-button">Save profile</button></form></section>}

        {role === 'ADMIN' ? <AdminDashboard data={dashboard} /> : <PersonalDashboard data={dashboard} role={role} profile={profile} />}

        {role === 'ADMIN' && <section className="panel" id="add-doctor"><div className="panel-heading"><div><span className="eyebrow">CARE TEAM</span><h2>Add a doctor</h2><p>Create the doctor’s account, profile, and weekly appointment schedule.</p></div><button type="button" className="panel-icon panel-toggle" aria-label={doctorFormOpen ? 'Close doctor form' : 'Open doctor form'} aria-expanded={doctorFormOpen} onClick={() => setDoctorFormOpen((open) => !open)}>{doctorFormOpen ? '−' : '+'}</button></div>{doctorFormOpen && <form className="booking-form" onSubmit={addDoctor}><label>Full name<input name="fullName" required maxLength="100" autoComplete="name" /></label><label>Email address<input name="email" type="email" required maxLength="100" autoComplete="email" /></label><label>Temporary password<input name="password" type="password" required minLength="8" maxLength="72" autoComplete="new-password" /></label><label>Department<select name="departmentId" value={departmentChoice} onChange={(event) => setDepartmentChoice(event.target.value)}><option value="new">Create new department</option>{departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>)}</select></label>{departmentChoice === 'new' && <label>New department name<input name="departmentName" required maxLength="100" placeholder="e.g. Cardiology" /></label>}<label>Specialization<input name="specialization" required maxLength="150" /></label><label>Qualification<input name="qualification" maxLength="100" /></label><label>Experience (years)<input name="experienceYears" type="number" min="0" step="1" required defaultValue="0" /></label><label>Consultation fee<input name="consultationFee" type="number" min="0" step="0.01" required defaultValue="0" /></label><label>Joining date<input name="joiningDate" type="date" /></label><label>Working days<select name="availableDays" multiple required size="5"><option value="MONDAY" selected>Monday</option><option value="TUESDAY" selected>Tuesday</option><option value="WEDNESDAY" selected>Wednesday</option><option value="THURSDAY" selected>Thursday</option><option value="FRIDAY" selected>Friday</option><option value="SATURDAY">Saturday</option><option value="SUNDAY">Sunday</option></select></label><label>Start time<input name="startTime" type="time" required defaultValue="09:00" /></label><label>End time<input name="endTime" type="time" required defaultValue="17:00" /></label><label>Appointment length (minutes)<input name="appointmentDurationMinutes" type="number" min="5" step="5" required defaultValue="30" /></label><label className="wide-field">Bio<textarea name="bio" rows="3" maxLength="1000" /></label><button className="primary-button" disabled={busy}>{busy ? 'Creating…' : 'Create doctor account'} <span>→</span></button></form>}</section>}

        {role === 'PATIENT' && <section className="panel booking-panel" id="book"><div className="panel-heading"><div><span className="eyebrow">SCHEDULE</span><h2>Book an appointment</h2><p>Choose a doctor and a time that works for you.</p></div><span className="panel-icon">✚</span></div>
          <form className="booking-form" onSubmit={book}><label>Doctor<select name="doctorId" required defaultValue=""><option value="" disabled>Select a doctor</option>{doctors.map((doctor) => <option key={doctor.id} value={doctor.id}>Dr. {doctor.fullName} · {doctor.specialization}</option>)}</select></label><label>Date and time<input name="appointmentDateTime" type="datetime-local" required /></label><label className="wide-field">Reason for visit<input name="reason" placeholder="A short note about what you need help with" maxLength="1000" /></label><button className="primary-button" disabled={busy}>{busy ? 'Sending…' : 'Request appointment'} <span>→</span></button></form>{bookingMessage && <div className={`alert ${bookingMessage.startsWith('Booking failed:') ? 'error' : 'success'}`}>{bookingMessage}</div>}
        </section>}

        {role !== 'ADMIN' && <section className="panel" id="appointments"><div className="panel-heading"><div><span className="eyebrow">YOUR CARE</span><h2>Appointments</h2></div><span className="count-badge">{appointments.length} total</span></div>
          {appointments.length === 0 ? <EmptyState title="No appointments yet" body={role === 'PATIENT' ? 'Book your first visit when you are ready.' : 'Your schedule is clear.'} /> : <div className="table-wrap"><table><thead><tr><th>WHEN</th><th>{role === 'PATIENT' ? 'DOCTOR' : 'PATIENT'}</th><th>REASON</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>{appointments.map((item) => <tr key={item.id}><td className="date-cell">{dateText(item.appointmentDateTime)}</td><td>{role === 'PATIENT' ? `Dr. ${item.doctorName}` : item.patientName}</td><td>{item.reason || 'General consultation'}</td><td><span className={`status status-${item.status?.toLowerCase()}`}>{item.status}</span></td><td>{role === 'DOCTOR' ? item.status === 'PENDING' ? <div className="row-actions"><button onClick={() => setAppointmentStatus(item.id, 'CONFIRMED')}>Confirm</button><button className="subtle-action" onClick={() => setAppointmentStatus(item.id, 'REJECTED')}>Decline</button></div> : item.status === 'CONFIRMED' ? <button className="subtle-action" onClick={() => setAppointmentStatus(item.id, 'COMPLETED')}>Complete visit</button> : item.status === 'COMPLETED' && !consultations.some((entry) => entry.appointmentId === item.id) ? <button className="subtle-action" onClick={() => setConsultationFor(item.id)}>Record consultation</button> : '—' : item.status === 'PENDING' || item.status === 'CONFIRMED' ? <button className="subtle-action" onClick={() => cancelAppointment(item.id)}>Cancel</button> : '—'}</td></tr>)}</tbody></table></div>}
        </section>}

        {role === 'DOCTOR' && consultationFor && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">MEDICAL RECORD</span><h2>Record consultation</h2><p>Appointment #{consultationFor}</p></div><button className="subtle-action" onClick={() => setConsultationFor(null)}>Close</button></div><form className="booking-form" onSubmit={saveConsultation}><label className="wide-field">Diagnosis<input name="diagnosis" required maxLength="2000" /></label><label className="wide-field">Clinical notes<textarea name="notes" rows="4" maxLength="2000" /></label><button className="primary-button">Save consultation <span>→</span></button></form></section>}

        {role === 'PATIENT' && <><section className="panel"><div className="panel-heading"><div><span className="eyebrow">HEALTH RECORD</span><h2>Consultation history</h2></div><span className="count-badge">{consultations.length} records</span></div>{consultations.length === 0 ? <EmptyState title="Your records will appear here" body="Completed consultations and clinical notes are saved to this history." /> : <div className="record-list">{consultations.map((record) => <article className="record-item" key={record.id}><div><b>{record.diagnosis}</b><p>{record.notes || 'No additional notes'}</p></div><time>{dateText(record.consultationDate)}</time></article>)}</div>}</section><section className="panel"><div className="panel-heading"><div><span className="eyebrow">PRESCRIPTIONS</span><h2>Medication instructions</h2></div><span className="count-badge">{prescriptions.length} prescriptions</span></div>{prescriptions.length === 0 ? <EmptyState title="No prescriptions yet" body="Prescriptions from your doctor will appear here." /> : <div className="record-list">{prescriptions.map((item) => <article className="record-item" key={item.id}><div><b>{item.medicineName} · {item.dosage}</b><p>{item.durationDays} days{item.instructions ? ` · ${item.instructions}` : ''}</p></div><time>{dateText(item.createdAt)}</time></article>)}</div>}</section><section className="panel"><div className="panel-heading"><div><span className="eyebrow">BILLING</span><h2>Invoices</h2></div><span className="count-badge">{invoices.length} invoices</span></div>{invoices.length === 0 ? <EmptyState title="No invoices yet" body="Invoices for completed appointments will show here." /> : <div className="table-wrap"><table><thead><tr><th>APPOINTMENT</th><th>AMOUNT</th><th>STATUS</th><th>ISSUED</th></tr></thead><tbody>{invoices.map((invoice) => <tr key={invoice.id}><td>#{invoice.appointmentId}</td><td>{invoice.currency} {Number(invoice.amount).toFixed(2)}</td><td><span className={`status status-${invoice.status.toLowerCase()}`}>{invoice.status}</span></td><td>{dateText(invoice.createdAt)}</td></tr>)}</tbody></table></div>}</section></>}

        {role === 'ADMIN' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">ACCESS CONTROL</span><h2>User accounts</h2></div><span className="count-badge">{users.length} users</span></div><div className="table-wrap"><table><thead><tr><th>NAME</th><th>EMAIL</th><th>ROLE</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>{users.map((account) => <tr key={account.id}><td>{account.fullName}</td><td>{account.email}</td><td>{account.role}</td><td><span className={`status ${account.active ? 'status-confirmed' : 'status-cancelled'}`}>{account.active ? 'Active' : 'Inactive'}</span></td><td><div className="row-actions"><button className="subtle-action" onClick={() => toggleUser(account.id, account.active)}>{account.active ? 'Deactivate' : 'Activate'}</button>{account.role !== 'ADMIN' && <button className="subtle-action" onClick={() => deleteUser(account.id, account.fullName)}>Delete</button>}</div></td></tr>)}</tbody></table></div></section>}

        {role === 'ADMIN' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">BILLING</span><h2>Invoice register</h2></div><span className="count-badge">{invoices.length} invoices</span></div>{invoices.length === 0 ? <EmptyState title="No invoices yet" body="Invoices are created when a doctor completes an appointment." /> : <div className="table-wrap"><table><thead><tr><th>APPOINTMENT</th><th>PATIENT ID</th><th>AMOUNT</th><th>STATUS</th><th>ACTION</th></tr></thead><tbody>{invoices.map((invoice) => <tr key={invoice.id}><td>#{invoice.appointmentId}</td><td>{invoice.patientId}</td><td>{invoice.currency} {Number(invoice.amount).toFixed(2)}</td><td><span className={`status status-${invoice.status.toLowerCase()}`}>{invoice.status}</span></td><td>{invoice.status === 'UNPAID' ? <button className="subtle-action" onClick={() => recordPayment(invoice.id)}>Record payment</button> : '—'}</td></tr>)}</tbody></table></div>}</section>}

        {role === 'ADMIN' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">DIRECTORY</span><h2>Doctor directory</h2></div><span className="count-badge">{doctors.length} doctors</span></div><div className="doctor-grid">{doctors.slice(0, 6).map((doctor) => <div className="doctor-card" key={doctor.id}><div className="doctor-avatar">{doctor.fullName?.slice(0, 1)}</div><div><b>Dr. {doctor.fullName}</b><p>{doctor.specialization}</p><small>{doctor.departmentName || 'MediCare clinic'}</small></div><span className={doctor.available ? 'availability on' : 'availability'}>{doctor.available ? 'Available' : 'Unavailable'}</span></div>)}</div></section>}

        <section className="panel notifications-panel" id="notifications"><div className="panel-heading"><div><span className="eyebrow">UPDATES</span><h2>Notifications</h2></div></div>{notifications.length === 0 ? <EmptyState title="You’re all caught up" body="Appointment updates will appear here." /> : <div className="notification-list">{notifications.slice(0, 8).map((item) => <button className={`notification-item ${item.read ? 'is-read' : ''}`} key={item.id} onClick={() => !item.read && markNotification(item.id)}><span className="notification-mark">✦</span><span className="notification-copy"><b>{item.title}</b><small>{item.message}</small><em>{dateText(item.createdAt)}</em></span>{!item.read && <span className="unread-dot" />}</button>)}</div>}</section>
        {role !== 'ADMIN' && <section className="panel"><div className="panel-heading"><div><span className="eyebrow">ACCOUNT</span><h2>Account options</h2><p>Deactivation keeps your records. Permanent deletion is available only without appointment history.</p></div></div><div className="row-actions"><button className="subtle-action" onClick={deactivateAccount}>Deactivate account</button><button className="subtle-action" onClick={deleteAccount}>Permanently delete account</button></div></section>}
        <footer className="footer">MediCare <span>·</span> Your health, thoughtfully supported</footer>
      </main>
    </div>
  )
}

function AuthScreen({ mode, setMode, onSubmit, busy, error }) {
  const [reset, setReset] = useState(false)
  const [resetEmail, setResetEmail] = useState('')
  const [resetSent, setResetSent] = useState(false)
  const [resetMessage, setResetMessage] = useState('')
  async function requestOtp(event) {
    event.preventDefault(); setResetMessage('')
    try { await api('/auth/password-reset/request', { method: 'POST', body: JSON.stringify({ email: resetEmail }) }); setResetSent(true); setResetMessage('If this address belongs to an active account, a reset code was sent.') }
    catch (e) { setResetMessage(e.message) }
  }
  async function submitReset(event) {
    event.preventDefault(); const data = new FormData(event.currentTarget); setResetMessage('')
    try { await api('/auth/password-reset/confirm', { method: 'POST', body: JSON.stringify({ email: resetEmail, otp: data.get('otp'), newPassword: data.get('newPassword') }) }); setReset(false); setResetSent(false); setResetMessage('Password changed. Sign in with the new password.') }
    catch (e) { setResetMessage(e.message) }
  }
  return <div className="auth-layout"><section className="auth-story"><a className="brand light-brand" href="#"><span className="brand-mark">✚</span><span>MediCare<small>CARE, CONNECTED</small></span></a><div className="story-content"><span className="story-kicker">A MORE PERSONAL KIND OF CARE</span><h1>Good health starts with feeling <i>heard.</i></h1><p>Appointments, trusted doctors, and your care journey — together in one calm, secure space.</p><div className="story-stats"><div><b>01</b><span>One place for your care</span></div><div><b>02</b><span>People who know your story</span></div></div></div><div className="story-foot">Thoughtful care, every step of the way.</div></section><section className="auth-main"><div className="auth-card"><span className="eyebrow">WELCOME TO MEDICARE</span><h2>{reset ? 'Reset your password' : mode === 'login' ? 'Sign in to your account' : 'Create your patient account'}</h2>{reset ? <><p className="auth-subtitle">We’ll email a one-time code to verify your account.</p>{resetMessage && <div className="alert">{resetMessage}</div>}{!resetSent ? <form className="auth-form" onSubmit={requestOtp}><label>Email address<input type="email" value={resetEmail} onChange={(e) => setResetEmail(e.target.value)} required /></label><button className="primary-button">Send reset code</button></form> : <form className="auth-form" onSubmit={submitReset}><label>Six-digit code<input name="otp" inputMode="numeric" pattern="[0-9]{6}" required /></label><label>New password<input name="newPassword" type="password" minLength="8" maxLength="72" required /></label><button className="primary-button">Set new password</button></form>}<div className="auth-switch"><button onClick={() => { setReset(false); setResetSent(false); setResetMessage('') }}>Back to sign in</button></div></> : <><p className="auth-subtitle">{mode === 'login' ? 'Enter your details to continue to your care portal.' : 'Your account gives you a secure place to manage your care.'}</p>{error && <div className="alert error">{error}</div>}<form onSubmit={onSubmit} className="auth-form">{mode === 'register' && <label>Full name<input name="fullName" autoComplete="name" placeholder="Your full name" required maxLength="100" /></label>}<label>Email address<input name="email" type="email" autoComplete="email" placeholder="you@example.com" required /></label><label>Password<input name="password" type="password" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} placeholder={mode === 'login' ? 'Your password' : 'At least 8 characters'} required minLength="8" maxLength="72" /></label><button className="primary-button full-button" disabled={busy}>{busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'} <span>→</span></button></form>{mode === 'login' && <div className="auth-switch"><button onClick={() => { setReset(true); setResetMessage('') }}>Forgot password?</button></div>}<div className="auth-switch">{mode === 'login' ? 'New to MediCare?' : 'Already have an account?'} <button onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>{mode === 'login' ? 'Create an account' : 'Sign in'}</button></div><div className="auth-security">⌑ &nbsp; Your information is protected with secure sign-in</div></>}</div><div className="mobile-story">Thoughtful care, every step of the way.</div></section></div>
}

function AdminDashboard({ data }) {
  const cards = [['Patients', data?.patients ?? '—', 'Registered patient profiles', '♧'], ['Doctors', data?.doctors ?? '—', 'Care team members', '✚'], ['Appointments', data?.appointments ?? '—', 'Across all schedules', '▤'], ['Needs attention', data?.pendingAppointments ?? '—', 'Pending requests', '◷']]
  return <section className="stats-grid">{cards.map(([label, value, note, icon]) => <article className="stat-card" key={label}><span className="stat-icon">{icon}</span><span className="stat-label">{label}</span><strong>{value}</strong><small>{note}</small></article>)}</section>
}

function PersonalDashboard({ data, role, profile }) {
  const first = data?.upcoming?.[0]
  const tiles = role === 'PATIENT'
    ? [['Upcoming visits', data?.upcomingAppointments ?? '—', 'Scheduled and awaiting confirmation'], ['Completed visits', data?.completedAppointments ?? '—', 'Visits in your care history'], ['Your care team', profile?.fullName ? '1' : '—', profile?.fullName ? `Dr. ${profile.fullName}` : 'Your care team']]
    : [['Today’s schedule', data?.upcomingAppointments ?? '—', 'Upcoming appointments'], ['Completed visits', data?.completedAppointments ?? '—', 'Visits marked complete'], ['Specialty', profile?.specialization ?? '—', profile?.departmentName ?? 'MediCare']]
  return <><section className="stats-grid personal-stats">{tiles.map(([label, value, note]) => <article className="stat-card" key={label}><span className="stat-label">{label}</span><strong>{value}</strong><small>{note}</small></article>)}</section><section className="next-visit"><div className="next-copy"><span className="eyebrow">NEXT UP</span><h2>{first ? (role === 'PATIENT' ? `Dr. ${first.doctorName}` : first.patientName) : 'Make room for your wellbeing'}</h2><p>{first ? `${dateText(first.appointmentDateTime)} · ${first.reason || 'Consultation'}` : 'Your upcoming visits and care updates will appear here.'}</p></div><div className="next-art"><div className="art-circle one" /><div className="art-circle two" /><span>✚</span></div></section></>
}

function EmptyState({ title, body }) { return <div className="empty-state"><span>✧</span><b>{title}</b><p>{body}</p></div> }

export default App
