<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "操作日志",
  "description": "记录登录、业务操作与越权访问审计，满足等级保护追溯要求。",
  "api": "/adm/oper-logs",
  "editable": false,
  "filters": [
    {
      "prop": "resultStatus",
      "label": "结果",
      "options": [
        {
          "label": "成功",
          "value": "SUCCESS"
        },
        {
          "label": "失败",
          "value": "FAIL"
        },
        {
          "label": "拒绝",
          "value": "DENIED"
        }
      ]
    }
  ],
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 80
    },
    {
      "prop": "module",
      "label": "模块",
      "width": 110
    },
    {
      "prop": "action",
      "label": "动作",
      "width": 150
    },
    {
      "prop": "bizType",
      "label": "业务类型",
      "width": 150
    },
    {
      "prop": "bizId",
      "label": "业务ID",
      "width": 90
    },
    {
      "prop": "resultStatus",
      "label": "结果",
      "width": 90
    },
    {
      "prop": "content",
      "label": "详情",
      "minWidth": 280
    },
    {
      "prop": "operatorId",
      "label": "操作人ID",
      "width": 95
    },
    {
      "prop": "clientIp",
      "label": "IP",
      "width": 125
    },
    {
      "prop": "createTime",
      "label": "时间",
      "width": 160,
      "type": "datetime"
    }
  ]
}
</script>
