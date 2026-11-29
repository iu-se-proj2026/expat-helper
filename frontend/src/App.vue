<script setup>
import { computed, onMounted, ref, toRef } from 'vue'

const BACKEND_TIMEOUT_MS = 10_000
const documents = ref([])
const loading = ref(true)
const backendUnavailable = ref(false)
const submitting = ref(false)
const error = ref('')
const search = ref('')
const selectedFile = ref(null)
const form = ref({ name: '', tags: [] })
const tagInput = ref('')
const editingDocument = ref(null)
const editForm = ref({ name: '', tags: [] })
const editTagInput = ref('')
const updating = ref(false)

const filteredDocuments = computed(() => {
  const query = search.value.trim().toLowerCase()
  if (!query) return documents.value
  return documents.value.filter((doc) =>
    [doc.name, doc.originalFilename, ...doc.tags].some((value) =>
      value.toLowerCase().includes(query),
    ),
  )
})

const tagCount = computed(() => new Set(documents.value.flatMap((doc) => doc.tags.map((tag) => tag.toLowerCase()))).size)

function addTags(tags, input) {
  const existing = new Set(tags.value.map((tag) => tag.toLowerCase()))
  for (const raw of input.value.split(',')) {
    const tag = raw.trim().slice(0, 50)
    if (tag && !existing.has(tag.toLowerCase())) {
      existing.add(tag.toLowerCase())
      tags.value.push(tag)
    }
  }
  input.value = ''
}

function addFormTags() {
  addTags(toRef(form.value, 'tags'), tagInput)
}

function addEditTags() {
  addTags(toRef(editForm.value, 'tags'), editTagInput)
}

function removeTag(tags, tag) {
  tags.value = tags.value.filter((item) => item !== tag)
}

async function loadDocuments({ initial = false } = {}) {
  loading.value = true
  error.value = ''
  const controller = new AbortController()
  const timeout = window.setTimeout(() => controller.abort(), BACKEND_TIMEOUT_MS)
  try {
    const response = await fetch('/api/documents', { signal: controller.signal })
    if (!response.ok) {
      if (initial) backendUnavailable.value = true
      throw new Error('Could not load your documents.')
    }
    documents.value = await response.json()
    backendUnavailable.value = false
  } catch (cause) {
    error.value = cause.message || 'Could not connect to the document service.'
    if (initial && (cause.name === 'AbortError' || cause instanceof TypeError)) {
      backendUnavailable.value = true
    }
  } finally {
    window.clearTimeout(timeout)
    loading.value = false
  }
}

async function uploadDocument() {
  error.value = ''
  if (!selectedFile.value) {
    error.value = 'Choose a file to upload.'
    return
  }
  addFormTags()
  submitting.value = true
  const data = new FormData()
  data.append('name', form.value.name)
  form.value.tags.forEach((tag) => data.append('tags', tag))
  data.append('file', selectedFile.value)
  try {
    const response = await fetch('/api/documents', { method: 'POST', body: data })
    if (!response.ok) {
      const body = await response.json().catch(() => ({}))
      throw new Error(body.detail || body.message || 'Upload failed. Please try again.')
    }
    form.value = { name: '', tags: [] }
    selectedFile.value = null
    document.querySelector('#file-input').value = ''
    await loadDocuments()
  } catch (cause) {
    error.value = cause.message || 'Upload failed. Please try again.'
  } finally {
    submitting.value = false
  }
}

async function deleteDocument(document) {
  if (!window.confirm(`Delete "${document.name}"? This cannot be undone.`)) return
  error.value = ''
  try {
    const response = await fetch(`/api/documents/${document.id}`, { method: 'DELETE' })
    if (!response.ok) throw new Error('Could not delete this document.')
    documents.value = documents.value.filter((item) => item.id !== document.id)
  } catch (cause) {
    error.value = cause.message || 'Could not delete this document.'
  }
}

function startEditing(document) {
  editingDocument.value = document
  editForm.value = { name: document.name, tags: [...document.tags] }
  editTagInput.value = ''
}

async function updateDocument() {
  if (!editingDocument.value) return
  addEditTags()
  updating.value = true
  error.value = ''
  try {
    const response = await fetch(`/api/documents/${editingDocument.value.id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(editForm.value),
    })
    if (!response.ok) throw new Error('Could not update this document.')
    const updated = await response.json()
    documents.value = documents.value.map((document) => document.id === updated.id ? updated : document)
    editingDocument.value = null
  } catch (cause) {
    error.value = cause.message || 'Could not update this document.'
  } finally {
    updating.value = false
  }
}

function formatSize(bytes) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

onMounted(() => loadDocuments({ initial: true }))
</script>

<template>
  <main v-if="backendUnavailable" class="connection-screen" role="alert">
    <section class="connection-card">
      <div class="eyebrow">SERVICE UNAVAILABLE</div>
      <h1>We can’t reach your document space</h1>
      <p>
        We couldn’t load your documents. Check that the backend is running and try again.
      </p>
      <button class="submit-button" type="button" :disabled="loading" @click="loadDocuments({ initial: true })">
        {{ loading ? 'Trying to connect…' : 'Try again' }}
      </button>
    </section>
  </main>

  <div v-else class="page-shell">
    <header class="topbar">
      <a class="brand" href="#" aria-label="Expat Bureaucracy Helper home">
        <span>Expat Bureaucracy Helper</span>
      </a>
      <div class="topbar-note"><span class="status-dot"></span> Your personal document space</div>
      <div class="avatar" aria-label="Your account">Y</div>
    </header>

    <main>
      <section class="overview" aria-label="Document overview">
        <div class="stat">
          <div><strong>{{ documents.length }}</strong><span>Documents saved</span></div>
        </div>
        <div class="stat-divider"></div>
        <div class="stat">
          <div><strong>{{ tagCount }}</strong><span>Tags in use</span></div>
        </div>
        <div class="overview-note">Your files are stored privately</div>
      </section>

      <div v-if="error" class="alert" role="alert">
        <span>{{ error }}</span><button class="alert-close" aria-label="Dismiss error" @click="error = ''">×</button>
      </div>

      <section class="workspace">
        <div class="documents-panel">
          <div class="section-heading">
            <div>
              <div class="eyebrow">YOUR FILING CABINET</div>
              <h2>Documents <span class="count">{{ documents.length }}</span></h2>
            </div>
            <label class="search">
              <input v-model="search" type="search" placeholder="Find a document" aria-label="Search documents" />
            </label>
          </div>

          <div v-if="loading" class="empty-state"><span class="loader"></span><p>Gathering your documents…</p></div>
          <div v-else-if="filteredDocuments.length" class="document-list">
            <article v-for="doc in filteredDocuments" :key="doc.id" class="document-row">
              <div class="document-info">
                <h3>{{ doc.name }}</h3>
                <p>{{ doc.originalFilename }} <span class="meta-separator">·</span> {{ formatSize(doc.fileSize) }}</p>
              </div>
              <div class="tag-list" aria-label="Tags">
                <span v-for="tag in doc.tags" :key="tag" class="tag">{{ tag }}</span>
              </div>
              <button class="text-button" :aria-label="`Edit ${doc.name}`" @click="startEditing(doc)">Edit</button>
              <a class="text-button" :href="`/api/documents/${doc.id}/download`" :download="doc.originalFilename" :aria-label="`Download ${doc.name}`">Download</a>
              <button class="text-button" :aria-label="`Delete ${doc.name}`" @click="deleteDocument(doc)">Delete</button>
            </article>
          </div>
          <div v-else class="empty-state">
            <h3>{{ search ? 'No matching documents' : 'Your cabinet is ready' }}</h3>
            <p>{{ search ? 'Try another search term.' : 'Add your first document using the form.' }}</p>
          </div>
        </div>

        <aside class="upload-panel">
          <div class="eyebrow">ADD TO YOUR CABINET</div>
          <h2>Save a document</h2>
          <p class="form-intro">Keep your important paperwork close at hand.</p>
          <form @submit.prevent="uploadDocument">
            <label class="field-label" for="doc-name">Document name</label>
            <input id="doc-name" v-model="form.name" class="text-input" type="text" maxlength="200" placeholder="e.g. Residence permit" required />

            <label class="field-label" for="doc-tags">Tags <span class="optional">OPTIONAL</span></label>
            <div v-if="form.tags.length" class="tag-list tag-editor">
              <span v-for="tag in form.tags" :key="tag" class="tag">
                {{ tag }}
                <button type="button" class="tag-remove" :aria-label="`Remove tag ${tag}`" @click="removeTag(toRef(form, 'tags'), tag)">×</button>
              </span>
            </div>
            <input id="doc-tags" v-model="tagInput" class="text-input" type="text" maxlength="50" placeholder="Type a tag, press Enter"
              @keydown.enter.prevent="addFormTags" @input="tagInput.includes(',') && addFormTags()" @blur="addFormTags" />

            <label class="field-label" for="file-input">Your file</label>
            <label class="file-drop" for="file-input">
              <strong>{{ selectedFile ? selectedFile.name : 'Choose a file to upload' }}</strong>
              <small>{{ selectedFile ? formatSize(selectedFile.size) : 'PDF, image or other file · up to 50 MB' }}</small>
              <input id="file-input" type="file" required @change="selectedFile = $event.target.files[0] || null" />
            </label>

            <button class="submit-button" type="submit" :disabled="submitting">
              {{ submitting ? 'Saving your document…' : 'Save document' }}
            </button>
          </form>
          <div class="privacy-note">Only you can access your documents.</div>
        </aside>
      </section>
    </main>

    <div v-if="editingDocument" class="modal-backdrop" @click.self="editingDocument = null">
      <section class="edit-modal" role="dialog" aria-modal="true" aria-labelledby="edit-title">
        <button class="modal-close" type="button" aria-label="Close" @click="editingDocument = null">×</button>
        <div class="eyebrow">YOUR FILING CABINET</div>
        <h2 id="edit-title">Edit document details</h2>
        <p class="form-intro">Update the name or tags. The file itself stays unchanged.</p>
        <form @submit.prevent="updateDocument">
          <label class="field-label" for="edit-name">Document name</label>
          <input id="edit-name" v-model="editForm.name" class="text-input" type="text" maxlength="200" required />
          <label class="field-label" for="edit-tags">Tags <span class="optional">OPTIONAL</span></label>
          <div v-if="editForm.tags.length" class="tag-list tag-editor">
            <span v-for="tag in editForm.tags" :key="tag" class="tag">
              {{ tag }}
              <button type="button" class="tag-remove" :aria-label="`Remove tag ${tag}`" @click="removeTag(toRef(editForm, 'tags'), tag)">×</button>
            </span>
          </div>
          <input id="edit-tags" v-model="editTagInput" class="text-input" type="text" maxlength="50" placeholder="Type a tag, press Enter"
            @keydown.enter.prevent="addEditTags" @input="editTagInput.includes(',') && addEditTags()" @blur="addEditTags" />
          <div class="modal-actions">
            <button class="cancel-button" type="button" @click="editingDocument = null">Cancel</button>
            <button class="submit-button" type="submit" :disabled="updating">{{ updating ? 'Saving…' : 'Save changes' }}</button>
          </div>
        </form>
      </section>
    </div>

    <footer><span>Expat Bureaucracy Helper</span></footer>
  </div>
</template>
