<template>
  <div class="versions-page">
    <div class="page-header">
      <h2>版本管理</h2>
      <a-space>
        <a-button @click="goBack">返回</a-button>
        <a-button type="primary" @click="refresh">刷新</a-button>
      </a-space>
    </div>
    <a-card>
      <div style="margin-bottom:12px;">
        <a-space>
          <a-button type="primary" @click="publishNow">发布为新版本</a-button>
          <a-button @click="createDraftVersion">生成版本草稿</a-button>
        </a-space>
      </div>
      <a-table :data-source="versions" :loading="loading" row-key="versionId" :pagination="false">
        <a-table-column title="版本" key="version" :customRender="renderVersion" />
        <a-table-column title="状态" key="status" dataIndex="status" />
        <a-table-column title="发布人" key="author" dataIndex="author" />
        <a-table-column title="时间" key="createdTime" dataIndex="createdTime" />
        <a-table-column title="备注" key="changelog" dataIndex="changelog" />
        <a-table-column title="操作" key="action" :customRender="renderActions" />
      </a-table>
    </a-card>
  </div>

</template>

<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { listVersions, publishVersion, createDraft, markStable, rollbackVersion, setOnline, setOffline, deleteVersionApi } from '@/api/versionController'
import { getDeployUrl } from '@/config/env'

const route = useRoute()
const router = useRouter()
const appId = route.params.id as string

const versions = ref<any[]>([])
const loading = ref(false)

const load = async () => {
  if (!appId) return
  loading.value = true
  try {
    const res = await listVersions({ appId })
    if (res.data.code === 0) {
      versions.value = res.data.data || []
    }
  } finally {
    loading.value = false
  }
}

const refresh = () => load()
const goBack = () => router.back()

const renderVersion = ({ record }: any) => {
  return h('div', {}, [
    h('strong', {}, record.versionName || ('v' + record.versionCode)),
    record.stable ? h('span', { style: 'margin-left:8px;color:#52c41a;' }, '稳定') : null
  ])
}

const openLink = (url?: string) => {
  if (url) window.open(url, '_blank')
}

const renderActions = ({ record }: any) => {
  return h('div', { style: 'display:flex;gap:8px;flex-wrap:wrap;' }, [
    h('a', { onClick: () => openLink(record.previewUrl) }, '预览'),
    h('a', { onClick: async () => { await markStable({ appId, versionId: record.versionId }); message.success('已设为稳定'); await load() } }, '设为稳定'),
    h('a', { onClick: async () => { await setOnline({ appId, versionId: record.versionId }); message.success('已上线'); await load() } }, '发布'),
    h('a', { onClick: async () => { await setOffline({ appId, versionId: record.versionId }); message.success('已下线'); await load() } }, '下线'),
    h('a', { onClick: async () => { await rollbackVersion({ appId, versionId: record.versionId }); message.success('已回滚'); await load() } }, '回滚'),
    h('a', { onClick: () => { if (record.deployUrl) { navigator.clipboard.writeText(record.deployUrl); message.success('已复制') } } }, '复制链接'),
    h('a', { style: 'color:#ff4d4f;', onClick: async () => { await deleteVersionApi({ appId, versionId: record.versionId }); message.success('已删除'); await load() } }, '删除'),
  ])
}

const publishNow = async () => {
  // 假设 deployKey 可由后续接口/页面带入，这里尝试从 query 读取或提示
  const deployKey = route.query.deployKey as string | undefined
  let url = ''
  if (deployKey) url = getDeployUrl(deployKey)
  if (!url) { message.warning('请先在对话页部署成功后再发布'); return }
  const res = await publishVersion({ appId, deployUrl: url })
  if (res.data.code === 0) { message.success('发布成功'); await load() }
}

const createDraftVersion = async () => {
  const res = await createDraft({ appId, versionName: 'draft-' + Date.now() })
  if (res.data.code === 0) { message.success('已创建草稿'); await load() }
}

onMounted(load)
</script>

<style scoped>
.versions-page {
  padding: 16px;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
</style>


