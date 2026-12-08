import { Navigate, Route, Routes } from 'react-router'

import { AppShell } from '@/components/AppShell'
import { AcessoPorIaPage } from '@/features/access-tokens/AcessoPorIaPage'
import { LoginPage } from '@/features/auth/LoginPage'
import { RequireAuth } from '@/features/auth/RequireAuth'
import { MethodologyPage } from '@/features/methodology/MethodologyPage'
import { AmeacasPage } from '@/features/threats/AmeacasPage'
import { DossieAmeacaPage } from '@/features/threats/DossieAmeacaPage'
import { EditarAmeacaPage } from '@/features/threats/EditarAmeacaPage'
import { NovaAmeacaPage } from '@/features/threats/NovaAmeacaPage'
import { ReavaliarAmeacaPage } from '@/features/threats/ReavaliarAmeacaPage'

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppShell />}>
          <Route index element={<Navigate to="/ameacas" replace />} />
          <Route path="/ameacas" element={<AmeacasPage />} />
          <Route path="/ameacas/nova" element={<NovaAmeacaPage />} />
          <Route path="/ameacas/:id" element={<DossieAmeacaPage />} />
          <Route path="/ameacas/:id/editar" element={<EditarAmeacaPage />} />
          <Route path="/ameacas/:id/reavaliar" element={<ReavaliarAmeacaPage />} />
          <Route path="/metodologias" element={<MethodologyPage />} />
          <Route path="/metodologias/:codigo" element={<MethodologyPage />} />
          <Route path="/acesso-por-ia" element={<AcessoPorIaPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
