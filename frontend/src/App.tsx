import { Navigate, Route, Routes } from 'react-router'

import { AppShell } from '@/components/AppShell'
import { LoginPage } from '@/features/auth/LoginPage'
import { RequireAuth } from '@/features/auth/RequireAuth'
import { MethodologyPage } from '@/features/methodology/MethodologyPage'

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppShell />}>
          <Route index element={<Navigate to="/metodologias" replace />} />
          <Route path="/metodologias" element={<MethodologyPage />} />
          <Route path="/metodologias/:codigo" element={<MethodologyPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
