import { defineStore } from 'pinia'
import { ref } from 'vue'
import { courseApi } from '../api'
import type { Course } from '../types'

const KEY = 'pathloom_course'

export const useCourseStore = defineStore('course', () => {
  const courses = ref<Course[]>([])
  const currentId = ref<number>(Number(localStorage.getItem(KEY)) || 0)
  const loaded = ref(false)

  const currentCourse = () => courses.value.find((item) => item.id === currentId.value)

  async function load() {
    if (loaded.value) {
      return courses.value
    }
    return courseApi
      .list()
      .then((list) => {
        courses.value = list
        loaded.value = true
        if (!currentId.value && list.length) {
          setCurrent(list[0].id)
        }
        return list
      })
      .catch((error) => {
        console.error('加载课程失败', error)
        return []
      })
  }

  function setCurrent(id: number) {
    currentId.value = id
    localStorage.setItem(KEY, String(id))
  }

  return { courses, currentId, loaded, currentCourse, load, setCurrent }
})
