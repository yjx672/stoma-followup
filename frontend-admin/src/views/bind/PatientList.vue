<template>
  <div>
    <GenericCrud ref="crudRef" v-bind="config">
      <template #cell-bindStatus="{ row }">
        <el-tag :type="row.bindStatus === 'BOUND' ? 'success' : 'info'" size="small">{{ bindLabel(row.bindStatus) }}</el-tag>
      </template>
      <template #cell-accountStatus="{ row }">
        <el-tag :type="row.accountStatus === 'ACTIVE' ? 'success' : row.accountStatus === 'CANCEL_PENDING' ? 'warning' : 'danger'" size="small">{{ accountLabel(row.accountStatus) }}</el-tag>
      </template>
    </GenericCrud>

    <el-dialog v-model="codeVisible" title="患者绑定码" width="420px" align-center>
      <div class="code-box" v-if="codeData">
        <img v-if="qrSrc" :src="qrSrc" alt="绑定二维码" class="qr" />
        <div class="code-num">{{ codeData.bindCode }}</div>
        <p class="muted">请患者使用手机扫码，或在小程序/H5 绑定页输入 6 位绑定码，并填写预留手机号完成绑定。</p>
        <p class="muted">有效期至：{{ String(codeData.expireAt || '').replace('T', ' ').slice(0, 16) }}</p>
        <el-button type="primary" plain @click="copyCode">复制绑定码</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import GenericCrud from '../../components/GenericCrud.vue'
import request from '../../utils/request'

const crudRef = ref()
const codeVisible = ref(false)
const codeData = ref(null)
const qrSrc = computed(() => {
  const b = codeData.value?.qrBase64
  if (!b) return ''
  return b.startsWith('data:') ? b : `data:image/png;base64,${b}`
})

function bindLabel(v) {
  return { BOUND: '已绑定', UNBOUND: '未绑定', UNBUNDLED: '已解绑' }[v] || v || '—'
}
function accountLabel(v) {
  return { ACTIVE: '正常', DISABLED: '停用', CANCEL_PENDING: '注销审核中', CANCELLED: '已注销', ANONYMIZED: '已匿名化' }[v] || v || '—'
}

async function openCode(row, reload) {
  try {
    const data = await request.post('/bind/codes', { patientId: row.id })
    codeData.value = data
    codeVisible.value = true
  } catch { /* interceptor 已提示 */ }
}

async function copyCode() {
  try {
    await navigator.clipboard.writeText(codeData.value.bindCode)
    ElMessage.success('绑定码已复制')
  } catch {
    ElMessage.info(`绑定码：${codeData.value.bindCode}`)
  }
}

const config = reactive({
  title: '患者档案',
  description: '维护患者基础档案、主管医护与账号绑定状态；可为患者生成绑定码、解绑或重置设备。',
  api: '/patients',
  actionWidth: 280,
  columns: [
    { prop: 'id', label: 'ID', width: 60 },
    { prop: 'patientName', label: '姓名', width: 105 },
    { prop: 'gender', label: '性别', width: 65, formatter: (v) => (v === 'M' ? '男' : v === 'F' ? '女' : v || '—') },
    { prop: 'phoneMasked', label: '手机号', width: 120 },
    { prop: 'birthYm', label: '出生年月', width: 100 },
    { prop: 'admissionNo', label: '住院号', width: 115 },
    { prop: 'diseaseCode', label: '病种', width: 140 },
    { prop: 'dischargeDate', label: '出院日期', width: 108, type: 'date' },
    { prop: 'ownerStaffName', label: '主管医护', width: 105 },
    { prop: 'bindStatus', label: '绑定状态', width: 100 },
    { prop: 'accountStatus', label: '账号状态', width: 115 },
  ],
  formFields: [
    { prop: 'patientName', label: '患者姓名', required: true },
    { prop: 'gender', label: '性别', type: 'select', default: 'M', options: [{ label: '男', value: 'M' }, { label: '女', value: 'F' }] },
    { prop: 'birthYm', label: '出生年月', placeholder: '如 1970-01' },
    { prop: 'admissionNo', label: '住院号', placeholder: '如 ZY20260001' },
    { prop: 'diseaseCode', label: '病种编码', type: 'select', default: 'colorectal_cancer', options: [{ label: '结直肠癌', value: 'colorectal_cancer' }, { label: '膀胱癌', value: 'bladder_cancer' }, { label: '其他', value: 'other' }] },
    { prop: 'dischargeDate', label: '出院日期', type: 'date' },
    { prop: 'ownerStaffId', label: '主管医护ID', type: 'number', default: 2, required: true },
    { prop: 'accountStatus', label: '账号状态', type: 'select', default: 'ACTIVE', options: [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }] },
  ],
  actions: [
    { label: '生成绑定码', type: 'primary', show: (row) => row.accountStatus === 'ACTIVE', handler: openCode },
    { label: '解绑', type: 'warning', show: (row) => row.bindStatus === 'BOUND', confirm: '确认解除该患者的设备绑定？解绑后患者端需重新扫码绑定。', successMessage: '解绑成功', request: { method: 'post', url: '/bind/patients/{id}/unbind', data: { reason: '医护端手动解绑' } } },
    { label: '重置', type: 'danger', show: (row) => row.bindStatus === 'BOUND', confirm: '确认重置该患者绑定？原设备令牌将立即失效。', successMessage: '重置成功', request: { method: 'post', url: '/bind/patients/{id}/reset', data: { reason: '医护端重置绑定' } } },
  ]
})
</script>

<style scoped>
.code-box { text-align: center; padding: 6px 8px 2px; }
.qr { width: 210px; height: 210px; border: 1px solid #e5e7eb; border-radius: 12px; padding: 6px; background: #fff; }
.code-num { font-size: 34px; font-weight: 800; letter-spacing: 7px; color: #14539c; margin: 12px 0 8px; font-family: ui-monospace, Menlo, Consolas, monospace; }
.code-box p { margin: 6px 0; font-size: 12.5px; line-height: 1.6; }
</style>