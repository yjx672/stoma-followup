<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "绑定留痕",
  "description": "记录患者绑定、解绑、改绑、重置、合并等操作，全部留痕可追溯。",
  "api": "/bind/logs",
  "searchable": false,
  "editable": false,
  "columns": [
    {
      "prop": "patientId",
      "label": "患者ID",
      "width": 80
    },
    {
      "prop": "actionType",
      "label": "操作类型",
      "width": 110
    },
    {
      "prop": "fromStaffId",
      "label": "原主管医护",
      "width": 100
    },
    {
      "prop": "toStaffId",
      "label": "目标医护",
      "width": 100
    },
    {
      "prop": "reason",
      "label": "原因",
      "minWidth": 200
    },
    {
      "prop": "operatorId",
      "label": "操作人ID",
      "width": 90
    },
    {
      "prop": "createTime",
      "label": "操作时间",
      "width": 165,
      "type": "datetime"
    }
  ]
}
</script>
