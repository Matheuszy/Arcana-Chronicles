import { useEffect } from 'react';

const editorsWithUnsavedChanges = new Set<symbol>();

export function hasUnsavedChanges(): boolean {
  return editorsWithUnsavedChanges.size > 0;
}

export function useUnsavedChanges(unsaved: boolean) {
  useEffect(() => {
    if (!unsaved) return;
    const editor = Symbol('editor');
    editorsWithUnsavedChanges.add(editor);
    return () => {
      editorsWithUnsavedChanges.delete(editor);
    };
  }, [unsaved]);
}
