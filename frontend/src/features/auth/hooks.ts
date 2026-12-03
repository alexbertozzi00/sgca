import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { fetchMe, login, logout, meQueryKey } from './api'

export function useCurrentUser() {
  return useQuery({ queryKey: meQueryKey, queryFn: fetchMe, staleTime: 60_000 })
}

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ username, password }: { username: string; password: string }) => login(username, password),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: meQueryKey })
    },
  })
}

export function useLogout() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: logout,
    onSettled: () => {
      // Remove todos os dados do operador anterior do cache.
      queryClient.clear()
      queryClient.setQueryData(meQueryKey, null)
    },
  })
}
