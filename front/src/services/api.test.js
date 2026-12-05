import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
const axiosMocks = vi.hoisted(() => {
  const request = vi.fn()
  return {
    request,
    create: vi.fn(() => ({ request })),
  }
})

vi.mock('axios', () => ({
  default: {
    create: axiosMocks.create,
    isAxiosError: (error) => error?.isAxiosError === true,
  },
}))

import {
  API_URL,
  apiRequest,
  cerrarSesion,
  iniciarSesion,
  registrarUsuario,
  restaurarSesion,
} from './api'
import { CLAVES } from '../utils/storage'

const usuario = {
  id: 7,
  run: '12345678-5',
  nombre: 'Cliente de Prueba',
  email: 'cliente@sonidovivo.cl',
  telefono: null,
  rol: 'CLIENTE',
}

const respuestaAuth = (accessToken, refreshToken) => ({
  accessToken,
  refreshToken,
  tokenType: 'Bearer',
  usuario,
})

describe('servicio de autenticación API', () => {
  beforeEach(() => {
    localStorage.clear()
    cerrarSesion()
    axiosMocks.request.mockReset()
  })

  afterEach(() => {
    cerrarSesion()
  })

  it('configura Axios usando la URL de entorno, sin un fallback embebido', () => {
    expect(API_URL).toBe(import.meta.env.VITE_API_URL)
  })

  it('inicia sesión con correo y guarda solo el refresh token', async () => {
    axiosMocks.request.mockResolvedValueOnce({
      data: respuestaAuth('access-1', 'refresh-1'),
      status: 200,
    })

    const sesion = await iniciarSesion('cliente@sonidovivo.cl', 'clave-segura')

    expect(sesion.rol).toBe('cliente')
    expect(axiosMocks.request).toHaveBeenCalledWith(
      expect.objectContaining({
        url: '/auth/login',
        method: 'POST',
        data: { email: 'cliente@sonidovivo.cl', password: 'clave-segura' },
      }),
    )
    expect(localStorage.getItem(CLAVES.refreshToken)).toBe('"refresh-1"')
    expect(localStorage.getItem(CLAVES.sesion)).toBeNull()
  })

  it('registra la cuenta usando el contrato del backend sin persistir tokens', async () => {
    const datos = {
      run: '12345678-5',
      nombre: 'Cliente de Prueba',
      email: 'cliente@sonidovivo.cl',
      telefono: '56912345678',
      password: 'clave-segura',
    }
    axiosMocks.request.mockResolvedValueOnce({
      data: respuestaAuth('access-1', 'refresh-1'),
      status: 201,
    })

    const nuevoUsuario = await registrarUsuario(datos)

    expect(nuevoUsuario).toMatchObject({ email: datos.email, rol: 'cliente' })
    expect(axiosMocks.request).toHaveBeenCalledWith(
      expect.objectContaining({ url: '/auth/registro', method: 'POST', data: datos }),
    )
    expect(localStorage.getItem(CLAVES.refreshToken)).toBeNull()
  })

  it('restaura la sesión con el refresh token tras recargar', async () => {
    localStorage.setItem(CLAVES.refreshToken, JSON.stringify('refresh-old'))
    axiosMocks.request.mockResolvedValueOnce({
      data: respuestaAuth('access-new', 'refresh-new'),
      status: 200,
    })

    const sesion = await restaurarSesion()

    expect(sesion).toMatchObject({ id: usuario.id, rol: 'cliente' })
    expect(axiosMocks.request).toHaveBeenCalledWith(
      expect.objectContaining({
        url: '/auth/refresh',
        method: 'POST',
        data: { refreshToken: 'refresh-old' },
      }),
    )
    expect(localStorage.getItem(CLAVES.refreshToken)).toBe('"refresh-new"')
  })

  it('renueva un access token rechazado y reintenta la solicitud protegida', async () => {
    axiosMocks.request
      .mockResolvedValueOnce({ data: respuestaAuth('access-old', 'refresh-old'), status: 200 })
      .mockRejectedValueOnce({
        isAxiosError: true,
        response: { data: { mensaje: 'Token vencido' }, status: 401 },
      })
      .mockResolvedValueOnce({ data: respuestaAuth('access-new', 'refresh-new'), status: 200 })
      .mockResolvedValueOnce({ data: { ok: true }, status: 200 })
    await iniciarSesion('cliente@sonidovivo.cl', 'clave-segura')

    await expect(apiRequest('/auth/me')).resolves.toEqual({ ok: true })

    expect(axiosMocks.request).toHaveBeenCalledTimes(4)
    expect(axiosMocks.request.mock.calls[1][0].headers.Authorization).toBe('Bearer access-old')
    expect(axiosMocks.request.mock.calls[2][0].url).toBe('/auth/refresh')
    expect(axiosMocks.request.mock.calls[3][0].headers.Authorization).toBe('Bearer access-new')
  })

  it('convierte errores HTTP Axios al contrato ApiError', async () => {
    axiosMocks.request.mockRejectedValueOnce({
      isAxiosError: true,
      response: {
        status: 409,
        data: { mensaje: 'Conflicto', detalles: { codigo: 'duplicado' } },
      },
    })

    await expect(apiRequest('/productos')).rejects.toMatchObject({
      name: 'ApiError',
      status: 409,
      message: 'Conflicto',
      details: { codigo: 'duplicado' },
    })
  })
})
