// @ts-ignore
/* eslint-disable */
import request from '@/request'

export async function listVersions(params: { appId: string }) {
  return request({
    url: `/api/version/list/${encodeURIComponent(params.appId)}`,
    method: 'GET',
  })
}

export async function publishVersion(params: { appId: string; versionName?: string; changelog?: string; deployUrl: string; previewUrl?: string; markStable?: boolean }) {
  const search = new URLSearchParams()
  if (params.versionName) search.set('versionName', params.versionName)
  if (params.changelog) search.set('changelog', params.changelog)
  search.set('deployUrl', params.deployUrl)
  if (params.previewUrl) search.set('previewUrl', params.previewUrl)
  if (params.markStable) search.set('markStable', String(params.markStable))
  return request({
    url: `/api/version/publish/${encodeURIComponent(params.appId)}`,
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    data: search.toString(),
  })
}

export async function markStable(params: { appId: string; versionId: string }) {
  return request({
    url: `/api/version/markStable/${encodeURIComponent(params.appId)}/${encodeURIComponent(params.versionId)}`,
    method: 'POST',
  })
}

export async function rollbackVersion(params: { appId: string; versionId: string }) {
  return request({
    url: `/api/version/rollback/${encodeURIComponent(params.appId)}/${encodeURIComponent(params.versionId)}`,
    method: 'POST',
  })
}

export async function createDraft(params: { appId: string; versionName?: string; changelog?: string; previewUrl?: string; author?: string }) {
  const search = new URLSearchParams()
  if (params.versionName) search.set('versionName', params.versionName)
  if (params.changelog) search.set('changelog', params.changelog)
  if (params.previewUrl) search.set('previewUrl', params.previewUrl)
  if (params.author) search.set('author', params.author)
  return request({
    url: `/api/version/draft/${encodeURIComponent(params.appId)}`,
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    data: search.toString(),
  })
}

export async function setOnline(params: { appId: string; versionId: string }) {
  return request({
    url: `/api/version/online/${encodeURIComponent(params.appId)}/${encodeURIComponent(params.versionId)}`,
    method: 'POST',
  })
}

export async function setOffline(params: { appId: string; versionId: string }) {
  return request({
    url: `/api/version/offline/${encodeURIComponent(params.appId)}/${encodeURIComponent(params.versionId)}`,
    method: 'POST',
  })
}

export async function deleteVersionApi(params: { appId: string; versionId: string }) {
  return request({
    url: `/api/version/delete/${encodeURIComponent(params.appId)}/${encodeURIComponent(params.versionId)}`,
    method: 'POST',
  })
}


