package com.example.dsa

object CReferenceSnippets {
    const val DLL_INSERT_BEGIN = """void insertAtBeginning(Playlist* pl, int songId) {
    PlaylistNode* node = malloc(sizeof(PlaylistNode));
    if (!node) return;
    node->songId = songId;
    node->prev = NULL;
    node->next = pl->head;
    if (pl->head) pl->head->prev = node;
    else { pl->tail = node; pl->current = node; }
    pl->head = node;
    pl->size++;
}"""

    const val DLL_INSERT_END = """void insertAtEnd(Playlist* pl, int songId) {
    PlaylistNode* node = malloc(sizeof(PlaylistNode));
    if (!node) return;
    node->songId = songId;
    node->next = NULL;
    node->prev = pl->tail;
    if (pl->tail) pl->tail->next = node;
    else { pl->head = node; pl->current = node; }
    pl->tail = node;
    pl->size++;
}"""

    const val DLL_INSERT_POS = """void insertAtPosition(Playlist* pl, int songId, int pos) {
    if (pos <= 0) { insertAtBeginning(pl, songId); return; }
    if (pos >= pl->size) { insertAtEnd(pl, songId); return; }
    PlaylistNode* cur = pl->head;
    for (int i = 0; i < pos; i++) cur = cur->next;
    PlaylistNode* node = malloc(sizeof(PlaylistNode));
    node->songId = songId;
    node->prev = cur->prev;
    node->next = cur;
    cur->prev->next = node;
    cur->prev = node;
    pl->size++;
}"""

    const val DLL_DELETE = """int deleteSongById(Playlist* pl, int songId) {
    PlaylistNode* cur = pl->head;
    while (cur && cur->songId != songId) cur = cur->next;
    if (!cur) return 0;
    if (cur->prev) cur->prev->next = cur->next;
    else pl->head = cur->next;
    if (cur->next) cur->next->prev = cur->prev;
    else pl->tail = cur->prev;
    if (pl->current == cur)
        pl->current = cur->next ? cur->next : cur->prev;
    free(cur);
    pl->size--;
    return 1;
}"""

    const val DLL_NEXT = """int navigateNext(Playlist* pl) {
    if (!pl->current || !pl->current->next) return -1;
    pl->current = pl->current->next;
    return pl->current->songId;
}"""

    const val DLL_PREV = """int navigatePrev(Playlist* pl) {
    if (!pl->current || !pl->current->prev) return -1;
    pl->current = pl->current->prev;
    return pl->current->songId;
}"""

    const val DLL_REVERSE = """void reversePlaylist(Playlist* pl) {
    PlaylistNode* cur = pl->head;
    PlaylistNode* tmp = NULL;
    while (cur) {
        tmp = cur->prev;
        cur->prev = cur->next;
        cur->next = tmp;
        cur = cur->prev;
    }
    tmp = pl->head;
    pl->head = pl->tail;
    pl->tail = tmp;
}"""

    const val DLL_MOVE = """void moveSong(Playlist* pl, int from, int to) {
    PlaylistNode* node = detachAt(pl, from);
    if (!node) return;
    attachAt(pl, node, to);
}"""

    const val QUEUE_ENQUEUE = """int enqueue(SongQueue* q, int songId) {
    if (q->size >= q->capacity) return 0; // Overflow
    QueueNode* node = malloc(sizeof(QueueNode));
    node->songId = songId;
    node->next = NULL;
    if (!q->rear) q->front = q->rear = node;
    else { q->rear->next = node; q->rear = node; }
    q->size++;
    return 1;
}"""

    const val QUEUE_DEQUEUE = """int dequeue(SongQueue* q) {
    if (!q->front) return -1; // Underflow
    QueueNode* old = q->front;
    int id = old->songId;
    q->front = old->next;
    if (!q->front) q->rear = NULL;
    free(old);
    q->size--;
    return id;
}"""

    const val STACK_PUSH = """void push(SongStack* s, int songId) {
    StackNode* node = malloc(sizeof(StackNode));
    if (!node) return;
    node->songId = songId;
    node->next = s->top;
    s->top = node;
    s->size++;
}"""

    const val STACK_POP = """int pop(SongStack* s) {
    if (!s->top) return -1; // Underflow
    StackNode* old = s->top;
    int id = old->songId;
    s->top = old->next;
    free(old);
    s->size--;
    return id;
}"""

    const val INSERTION_SORT = """void insertionSortSongs(Song arr[], int n) {
    for (int i = 1; i < n; i++) {
        Song key = arr[i];
        int j = i - 1;
        while (j >= 0 && compareSongs(&arr[j], &key) > 0) {
            arr[j + 1] = arr[j];
            j--;
        }
        arr[j + 1] = key;
    }
}"""

    const val MERGE_SORT = """void mergeSortSongs(Song arr[], Song tmp[], int l, int r) {
    if (l >= r) return;
    int m = l + (r - l) / 2;
    mergeSortSongs(arr, tmp, l, m);
    mergeSortSongs(arr, tmp, m + 1, r);
    mergeHalves(arr, tmp, l, m, r);
}"""

    const val BST_INSERT = """BSTNode* bstInsert(BSTNode* root, const char* title, int id) {
    if (!root) return createBstNode(title, id);
    int cmp = strcasecmp(title, root->title);
    if (cmp < 0 || (cmp == 0 && id < root->songId))
        root->left = bstInsert(root->left, title, id);
    else
        root->right = bstInsert(root->right, title, id);
    return root;
}"""

    const val BST_SEARCH = """void bstSearchByTitle(BSTNode* root, const char* query) {
    if (!root) return;
    int cmp = strcasecmp(query, root->title);
    if (cmp == 0) {
        recordMatch(root->songId);
        bstSearchByTitle(root->right, query); // Duplicates
    } else if (cmp < 0)
        bstSearchByTitle(root->left, query);
    else
        bstSearchByTitle(root->right, query);
}"""

    const val BST_DELETE = """BSTNode* bstDelete(BSTNode* root, const char* title, int id) {
    if (!root) return NULL;
    int cmp = compareKey(title, id, root->title, root->songId);
    if (cmp < 0) root->left = bstDelete(root->left, title, id);
    else if (cmp > 0) root->right = bstDelete(root->right, title, id);
    else {
        if (!root->left) return replaceAndFree(root, root->right);
        if (!root->right) return replaceAndFree(root, root->left);
        BSTNode* s = findMin(root->right);
        copyKey(root, s);
        root->right = bstDelete(root->right, s->title, s->songId);
    }
    return root;
}"""

    const val BST_TRAVERSAL = """void bstInorder(BSTNode* root) {
    if (!root) return;
    bstInorder(root->left);
    visitSong(root->songId);
    bstInorder(root->right);
}"""
}
