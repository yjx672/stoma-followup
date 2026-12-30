<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "用户管理",
  "description": "管理科室工作账号、角色分配与账号状态。",
  "api": "/adm/users",
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "username",
      "label": "账号",
      "width": 120
    },
    {
      "prop": "displayName",
      "label": "姓名",
      "width": 110
    },
    {
      "prop": "roleNames",
      "label": "角色",
      "width": 120
    },
    {
      "prop": "deptName",
      "label": "科室",
      "width": 150
    },
    {
      "prop": "staffNo",
      "label": "工号",
      "width": 95
    },
    {
      "prop": "phoneMasked",
      "label": "手机号",
      "width": 120
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 80
    },
    {
      "prop": "lastLoginAt",
      "label": "最近登录",
      "width": 160,
      "type": "datetime"
    },
    {
      "prop": "createTime",
      "label": "创建时间",
      "width": 160,
      "type": "datetime"
    }
  ],
  "formFields": [
    {
      "prop": "username",
      "label": "登录账号",
      "required": true,
      "disabledOnEdit": true
    },
    {
      "prop": "password",
      "label": "初始密码",
      "placeholder": "不填则默认 123456",
      "required": false
    },
    {
      "prop": "displayName",
      "label": "姓名",
      "required": true
    },
    {
      "prop": "roleCode",
      "label": "角色",
      "type": "select",
      "default": "MEDICAL",
      "options": [
        {
          "label": "医护人员",
          "value": "MEDICAL"
        },
        {
          "label": "科室负责人",
          "value": "DEPT_ADMIN"
        }
      ]
    },
    {
      "prop": "deptId",
      "label": "科室ID",
      "type": "number",
      "default": 1,
      "required": true
    },
    {
      "prop": "staffNo",
      "label": "工号",
      "default": "A002"
    },
    {
      "prop": "staffPosition",
      "label": "岗位",
      "type": "select",
      "default": "NURSE",
      "options": [
        {
          "label": "护理",
          "value": "NURSE"
        },
        {
          "label": "医生",
          "value": "DOCTOR"
        },
        {
          "label": "科室负责人",
          "value": "DEPT_HEAD"
        }
      ]
    },
    {
      "prop": "title",
      "label": "职称",
      "default": "护师"
    },
    {
      "prop": "phone",
      "label": "手机号",
      "placeholder": "11位手机号"
    }
  ],
  "actions": [
    {
      "label": "重置密码",
      "type": "warning",
      "confirm": "确认将该账号密码重置为初始密码 123456？",
      "successMessage": "密码已重置",
      "request": {
        "method": "put",
        "url": "/adm/users/{id}/reset-password",
        "data": {
          "newPassword": "123456"
        }
      }
    },
    {
      "label": "停用",
      "type": "danger",
      "show": "ROW.status === \"ACTIVE\"",
      "confirm": "确认停用该账号？",
      "successMessage": "已停用",
      "request": {
        "method": "put",
        "url": "/adm/users/{id}/status",
        "data": {
          "status": "DISABLED"
        }
      }
    },
    {
      "label": "启用",
      "type": "success",
      "show": "ROW.status !== \"ACTIVE\"",
      "confirm": "确认启用该账号？",
      "successMessage": "已启用",
      "request": {
        "method": "put",
        "url": "/adm/users/{id}/status",
        "data": {
          "status": "ACTIVE"
        }
      }
    }
  ]
}
</script>
