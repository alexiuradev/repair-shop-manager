import { useEffect, useState } from 'react'
import { apiGet } from '../api/client'

interface ApiState<T> {
  data: T | undefined
  error: string | undefined
  loading: boolean
}

export function useApi<T>(path: string | null, refreshToken = 0): ApiState<T> {
  const [state, setState] = useState<ApiState<T>>({
    data: undefined,
    error: undefined,
    loading: Boolean(path),
  })

  useEffect(() => {
    if (!path) {
      setState({ data: undefined, error: undefined, loading: false })
      return
    }

    const controller = new AbortController()
    setState({ data: undefined, error: undefined, loading: true })

    apiGet<T>(path, controller.signal)
      .then((data) => setState({ data, error: undefined, loading: false }))
      .catch((error: unknown) => {
        if (error instanceof DOMException && error.name === 'AbortError') return
        setState({
          data: undefined,
          error: error instanceof Error ? error.message : 'The request failed.',
          loading: false,
        })
      })

    return () => controller.abort()
  }, [path, refreshToken])

  return state
}
