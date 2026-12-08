import type { ReactNode } from 'react'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'

type Props = {
  titulo: string
  onConfirmar: () => void
  /** Botão que abre a confirmação. */
  children: ReactNode
}

/** Confirmação da exclusão definitiva de uma ameaça (dossiê e central). */
export function ConfirmarExclusao({ titulo, onConfirmar, children }: Props) {
  return (
    <AlertDialog>
      <AlertDialogTrigger asChild>{children}</AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogTitle>Excluir “{titulo}”?</AlertDialogTitle>
        <AlertDialogDescription>
          A ameaça e todas as suas avaliações serão apagadas permanentemente. Essa ação não pode ser desfeita.
        </AlertDialogDescription>
        <AlertDialogFooter>
          <AlertDialogCancel>Cancelar</AlertDialogCancel>
          <AlertDialogAction onClick={onConfirmar}>Excluir</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
