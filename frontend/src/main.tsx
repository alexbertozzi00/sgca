import './index.css'

import { QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'

import { App } from './App'
import { meQueryKey } from './features/auth/api'
import { ApiError } from './lib/api'

const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({
    onError: (error) => {
      // Sessão expirada: marca o operador como deslogado e o RequireAuth redireciona.
      if (error instanceof ApiError && error.status === 401) queryClient.setQueryData(meQueryKey, null)
    },
  }),
  defaultOptions: {
    queries: {
      // Não repetir erros de autenticação/autorização.
      retry: (failureCount, error) =>
        !(error instanceof ApiError && error.status >= 400 && error.status < 500) && failureCount < 2,
      refetchOnWindowFocus: false,
    },
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
)
