<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "提示词模板",
  "description": "配置智能问答系统提示词；修改后需重新确认生效。",
  "api": "/ai/prompts",
  "searchable": false,
  "columns": [
    {
      "prop": "promptCode",
      "label": "模板编码",
      "width": 150
    },
    {
      "prop": "promptName",
      "label": "模板名称",
      "width": 170
    },
    {
      "prop": "modelProvider",
      "label": "模型提供方",
      "width": 110
    },
    {
      "prop": "temperature",
      "label": "温度",
      "width": 80
    },
    {
      "prop": "maxTokens",
      "label": "最大Token",
      "width": 95
    },
    {
      "prop": "configStatus",
      "label": "配置状态",
      "width": 130
    },
    {
      "prop": "version",
      "label": "版本",
      "width": 70
    },
    {
      "prop": "effectiveDate",
      "label": "生效日期",
      "width": 110,
      "type": "date"
    },
    {
      "prop": "systemPrompt",
      "label": "提示词内容",
      "minWidth": 260
    }
  ],
  "formFields": [
    {
      "prop": "promptCode",
      "label": "模板编码",
      "required": true,
      "placeholder": "如 STOMA_QA_V1"
    },
    {
      "prop": "promptName",
      "label": "模板名称",
      "required": true,
      "default": "造口智能问答提示词"
    },
    {
      "prop": "modelProvider",
      "label": "模型提供方",
      "type": "select",
      "default": "MOCK",
      "options": [
        {
          "label": "MOCK（本地演示）",
          "value": "MOCK"
        },
        {
          "label": "QWEN（通义千问）",
          "value": "QWEN"
        },
        {
          "label": "OLLAMA（本地模型）",
          "value": "OLLAMA"
        }
      ]
    },
    {
      "prop": "temperature",
      "label": "温度",
      "type": "number",
      "min": 0,
      "max": 2,
      "default": 0.3
    },
    {
      "prop": "maxTokens",
      "label": "最大Token",
      "type": "number",
      "default": 600,
      "max": 4000
    },
    {
      "prop": "systemPrompt",
      "label": "系统提示词",
      "type": "textarea",
      "required": true,
      "span": 2,
      "placeholder": "仅依据院内知识库用通俗中文回答，不作诊断，提醒及时就医"
    }
  ],
  "actions": [
    {
      "label": "确认生效",
      "type": "success",
      "show": "ROW.configStatus !== \"CONFIRMED\"",
      "confirm": "确认该提示词模板生效？",
      "successMessage": "已确认生效",
      "request": {
        "method": "post",
        "url": "/ai/prompts/{id}/confirm"
      }
    }
  ]
}
</script>
