<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "问答记录",
  "description": "查看患者智能问答记录、急症命中、知识库引用与模型降级情况。",
  "api": "/ai/qa-records",
  "editable": false,
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 80
    },
    {
      "prop": "patientName",
      "label": "患者",
      "width": 110
    },
    {
      "prop": "questionText",
      "label": "患者提问",
      "minWidth": 220
    },
    {
      "prop": "hitEmergency",
      "label": "命中急症",
      "width": 90,
      "type": "bool"
    },
    {
      "prop": "matchedKeyword",
      "label": "命中词",
      "width": 100
    },
    {
      "prop": "answerText",
      "label": "回答内容",
      "minWidth": 280
    },
    {
      "prop": "sourceType",
      "label": "来源",
      "width": 100
    },
    {
      "prop": "degraded",
      "label": "降级",
      "width": 70,
      "type": "bool"
    },
    {
      "prop": "ticketId",
      "label": "关联工单",
      "width": 90
    },
    {
      "prop": "createTime",
      "label": "提问时间",
      "width": 160,
      "type": "datetime"
    }
  ]
}
</script>
